(ns build
  (:require [babashka.fs :as fs]
            [clj-yaml.core :as yaml]
            [clojure.string :as str]
            [types :as t]
            [utils :as u]))

(defn prepare-context
  ([conf-name] (prepare-context conf-name (u/now-stamp) "resume" nil))
  ([conf-name ts] (prepare-context conf-name ts "resume" nil))
  ([conf-name ts template] (prepare-context conf-name ts template nil))
  ([conf-name ts template data-modules]
   (let [modules (or data-modules (u/load-data-modules))
         conf-path (str u/confs-dir "/" conf-name ".edn")
         _ (when-not (fs/exists? conf-path)
             (throw (ex-info (str "Conf not found: " conf-name) {:conf conf-name :path conf-path})))
         conf (u/load-edn conf-path)
         resolved (u/resolve-refs conf modules)
         version (u/conf-version resolved)
         data-hash (u/sha256-short (pr-str resolved))
         out-dir (u/dist-conf-dir conf-name version)
         yaml-path (str out-dir "/" conf-name "-" ts ".yaml")]
     (t/make-conf-context
      {:conf-name conf-name
       :template (or template "resume")
       :ts ts
       :version version
       :data-hash data-hash
       :resolved resolved
       :out-dir out-dir
       :yaml-path yaml-path}))))

(defn build-yaml!
  "Builds YAML data file from a ConfContext."
  [{:keys [conf-name template version data-hash resolved out-dir yaml-path]}]
  (let [generated-at (str (java.time.OffsetDateTime/now))
        enriched (assoc resolved :build {:version version
                                         :hash data-hash
                                         :template (or template "resume")
                                         :generated-at generated-at
                                         :status "generated"})]
    (fs/create-dirs out-dir)
    (spit yaml-path (yaml/generate-string enriched :dumper-options {:flow-style :block}))
    (t/make-build-result
     {:conf conf-name
      :template template
      :version version
      :hash data-hash
      :generated-at generated-at
      :status "generated"
      :output yaml-path})))

(defn- ensure-yaml! [ctx]
  (when-not (fs/exists? (:yaml-path ctx))
    (build-yaml! ctx))
  ctx)

(defn build-pdf!
  "Compiles Typst PDF from a ConfContext."
  [{:keys [conf-name ts template out-dir yaml-path] :as ctx}]
  (ensure-yaml! ctx)
  (let [pdf-path (str out-dir "/" conf-name "-" ts ".pdf")]
    (fs/create-dirs out-dir)
    (u/run-typst! {:yaml-path yaml-path :template template :out-path pdf-path :extra-args []})
    pdf-path))

(defn build-img!
  "Renders PNG images from a ConfContext."
  [{:keys [conf-name ts template out-dir yaml-path] :as ctx}]
  (ensure-yaml! ctx)
  (let [img-pattern (str out-dir "/" conf-name "-" ts "-{p}.png")]
    (fs/create-dirs out-dir)
    (u/run-typst! {:yaml-path yaml-path
                   :template template
                   :out-path img-pattern
                   :extra-args ["--format" "png" "--ppi" "144"]})
    out-dir))

(defn build-html!
  "Exports HTML from a ConfContext."
  [{:keys [conf-name ts template out-dir yaml-path] :as ctx}]
  (ensure-yaml! ctx)
  (let [html-path (str out-dir "/" conf-name "-" ts ".html")]
    (fs/create-dirs out-dir)
    (u/run-typst! {:yaml-path yaml-path
                   :template template
                   :out-path html-path
                   :extra-args ["--features" "html" "--format" "html" "--input" "format=html"]})
    html-path))

(def ^:private step-fns
  {:yaml build-yaml!
   :pdf  build-pdf!
   :img  build-img!
   :html build-html!})

(def all-steps [:yaml :pdf :img :html])

(defn build-resume!
  "Runs the requested pipeline steps for a single conf and returns a result map."
  [{:keys [conf-name ts template steps data-modules on-step]
    :or {ts (u/now-stamp) template "resume" steps all-steps}}]
  (let [t0 (System/currentTimeMillis)]
    (try
      (let [ctx (prepare-context conf-name ts template data-modules)
            step-results
            (reduce
             (fn [acc step]
               (let [f (get step-fns step)]
                 (when-not f
                   (throw (ex-info (str "Unknown build step: " step) {:step step})))
                 (let [out (f ctx)]
                   (when on-step (on-step step :ok))
                   (assoc acc step {:status :ok :output out}))))
             {}
             steps)
            elapsed (- (System/currentTimeMillis) t0)]
        {:conf conf-name
         :version (:version ctx)
         :out-dir (:out-dir ctx)
         :status :ok
         :steps step-results
         :elapsed-ms elapsed})
      (catch Exception e
        (let [elapsed (- (System/currentTimeMillis) t0)]
          {:conf conf-name
           :status :error
           :error (.getMessage e)
           :elapsed-ms elapsed})))))

(defn- format-step-badges [steps completed-set failed?]
  (str/join "  "
            (for [s steps]
              (cond
                (contains? completed-set s) (u/color "32" (str (name s) " ✓"))
                failed?                     (u/color "31" (str (name s) " ✗"))
                :else                       (u/color "90" (str (name s) " ·"))))))

(defn batch-build!
  "Batch builds one or more confs with clean CLI progress output."
  ([confs] (batch-build! confs all-steps "resume"))
  ([confs steps] (batch-build! confs steps "resume"))
  ([confs steps template]
   (let [confs (vec confs)
         total (count confs)
         ts (u/now-stamp)
         t0 (System/currentTimeMillis)
         data-modules (u/load-data-modules)
         max-name (apply max 10 (map count confs))
         step-label (str/join " → " (map name steps))]
     (println (u/color "1;36" (format "Building %d resume%s (%s)"
                                      total (if (= total 1) "" "s") step-label)))
     (let [results
           (mapv
            (fn [idx conf-name]
              (let [n (inc idx)
                    done-steps (atom #{})
                    res (build-resume! {:conf-name conf-name
                                        :ts ts
                                        :template template
                                        :steps steps
                                        :data-modules data-modules
                                        :on-step (fn [s _] (swap! done-steps conj s))})
                    pct (int (Math/round (* 100.0 (/ (double n) (double total)))))
                    bar (u/progress-bar n total 12)
                    padded-name (format (str "%-" max-name "s") conf-name)
                    badges (format-step-badges steps @done-steps (= :error (:status res)))
                    dur (u/format-duration (:elapsed-ms res))
                    prefix (format "[%2d/%2d] %s %3d%%" n total bar pct)]
                (if (= :ok (:status res))
                  (println (format "%s  %s  %s  (%s)"
                                   (u/color "36" prefix)
                                   (u/color "1" padded-name)
                                   badges
                                   (u/color "90" dur)))
                  (do
                    (println (format "%s  %s  %s  (%s)"
                                     (u/color "31" prefix)
                                     (u/color "1;31" padded-name)
                                     badges
                                     (u/color "90" dur)))
                    (println (u/color "31" (str "        ↳ " (:error res))))))
                res))
            (range total)
            confs)
           total-ms (- (System/currentTimeMillis) t0)
           ok-count (count (filter #(= :ok (:status %)) results))
           err-count (- total ok-count)]
       (println)
       (if (zero? err-count)
         (println (u/color "1;32" (format "✓ Built %d/%d resumes in %s → %s"
                                          ok-count total (u/format-duration total-ms) u/dist-dir)))
         (println (u/color "1;31" (format "✗ Completed with %d failure(s) (%d/%d succeeded in %s)"
                                          err-count ok-count total (u/format-duration total-ms)))))
       {:results results
        :ok-count ok-count
        :err-count err-count
        :elapsed-ms total-ms}))))

;; Backwards-compatible single-conf entrypoints
(defn yaml:data:build
  ([conf-name] (yaml:data:build conf-name (u/now-stamp) "resume"))
  ([conf-name ts] (yaml:data:build conf-name ts "resume"))
  ([conf-name ts template]
   (build-yaml! (prepare-context conf-name ts template))))

(defn typst:pdf:compile
  ([conf-name] (typst:pdf:compile conf-name (u/now-stamp) "resume"))
  ([conf-name ts] (typst:pdf:compile conf-name ts "resume"))
  ([conf-name ts template]
   (build-pdf! (prepare-context conf-name ts template))))

(defn typst:img:render
  ([conf-name] (typst:img:render conf-name (u/now-stamp) "resume"))
  ([conf-name ts] (typst:img:render conf-name ts "resume"))
  ([conf-name ts template]
   (build-img! (prepare-context conf-name ts template))))

(defn typst:html:export
  ([conf-name] (typst:html:export conf-name (u/now-stamp) "resume"))
  ([conf-name ts] (typst:html:export conf-name ts "resume"))
  ([conf-name ts template]
   (build-html! (prepare-context conf-name ts template))))

(defn resume:all:build
  ([conf-name] (resume:all:build conf-name "resume"))
  ([conf-name template]
   (build-resume! {:conf-name conf-name :template template})))
