(ns build
  (:require [babashka.fs :as fs]
            [clj-yaml.core :as yaml]
            [clojure.string :as str]
            [types :as t]
            [utils :as u]))

(defn prepare-context
  ([conf-name] (prepare-context conf-name "resume" nil))
  ([conf-name template] (prepare-context conf-name template nil))
  ([conf-name template data-modules]
   (let [modules (or data-modules (u/load-data-modules))
         conf-path (str u/confs-dir "/" conf-name ".edn")
         _ (when-not (fs/exists? conf-path)
             (throw (ex-info (str "Conf not found: " conf-name) {:conf conf-name :path conf-path})))
         conf (u/load-edn conf-path)
         resolved (u/resolve-refs conf modules)
         version (u/conf-version resolved)
         out-dir (u/dist-conf-dir conf-name version)
         yaml-path (str out-dir "/" conf-name ".yaml")]
     (t/make-conf-context
      {:conf-name conf-name
       :template (or template "resume")
       :version version
       :resolved resolved
       :out-dir out-dir
       :yaml-path yaml-path}))))

(defn build-yaml!
  "Builds YAML data file from a ConfContext (overwrites existing file)."
  [{:keys [conf-name template version resolved out-dir yaml-path]}]
  (let [enriched (assoc resolved :build {:version version
                                         :template (or template "resume")
                                         :status "generated"})]
    (fs/create-dirs out-dir)
    (spit yaml-path (yaml/generate-string enriched :dumper-options {:flow-style :block}))
    (t/make-build-result
     {:conf conf-name
      :template template
      :version version
      :status "generated"
      :output yaml-path})))

(defn- ensure-yaml! [ctx]
  (when-not (fs/exists? (:yaml-path ctx))
    (build-yaml! ctx))
  ctx)

(defn build-pdf!
  "Compiles Typst PDF from a ConfContext (overwrites existing file)."
  [{:keys [conf-name template out-dir yaml-path] :as ctx}]
  (ensure-yaml! ctx)
  (let [pdf-path (str out-dir "/" conf-name ".pdf")]
    (fs/create-dirs out-dir)
    (u/run-typst! {:yaml-path yaml-path :template template :out-path pdf-path :extra-args []})
    pdf-path))

(defn build-img!
  "Renders PNG images from a ConfContext (overwrites existing files)."
  [{:keys [conf-name template out-dir yaml-path] :as ctx}]
  (ensure-yaml! ctx)
  (let [img-pattern (str out-dir "/" conf-name "-{p}.png")]
    (fs/create-dirs out-dir)
    (u/run-typst! {:yaml-path yaml-path
                   :template template
                   :out-path img-pattern
                   :extra-args ["--format" "png" "--ppi" "144"]})
    out-dir))

(defn build-html!
  "Exports HTML from a ConfContext (overwrites existing file)."
  [{:keys [conf-name template out-dir yaml-path] :as ctx}]
  (ensure-yaml! ctx)
  (let [html-path (str out-dir "/" conf-name ".html")]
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
  [{:keys [conf-name template steps data-modules on-step]
    :or {template "resume" steps all-steps}}]
  (let [t0 (System/currentTimeMillis)]
    (try
      (let [ctx (prepare-context conf-name template data-modules)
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

(defn clean-dist!
  "Removes all files and subdirectories inside dir (defaults to u/dist-dir)."
  ([] (clean-dist! u/dist-dir))
  ([dir]
   (if (fs/exists? dir)
     (let [entries (vec (fs/list-dir dir))
           n (count entries)]
       (doseq [entry entries]
         (fs/delete-tree entry))
       (println (u/color "1;33" (format "✓ Cleared %d entr%s from %s"
                                        n (if (= n 1) "y" "ies") dir)))
       {:dir dir :removed n})
     (do
       (fs/create-dirs dir)
       (println (u/color "90" (format "Nothing to clean (%s)" dir)))
       {:dir dir :removed 0}))))

(defn batch-build!
  "Batch builds one or more confs with clean CLI progress output."
  ([confs] (batch-build! confs all-steps "resume"))
  ([confs steps] (batch-build! confs steps "resume"))
  ([confs steps template]
   (let [confs (vec confs)
         total (count confs)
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
  ([conf-name] (yaml:data:build conf-name "resume"))
  ([conf-name template]
   (build-yaml! (prepare-context conf-name template))))

(defn typst:pdf:compile
  ([conf-name] (typst:pdf:compile conf-name "resume"))
  ([conf-name template]
   (build-pdf! (prepare-context conf-name template))))

(defn typst:img:render
  ([conf-name] (typst:img:render conf-name "resume"))
  ([conf-name template]
   (build-img! (prepare-context conf-name template))))

(defn typst:html:export
  ([conf-name] (typst:html:export conf-name "resume"))
  ([conf-name template]
   (build-html! (prepare-context conf-name template))))

(defn resume:all:build
  ([conf-name] (resume:all:build conf-name "resume"))
  ([conf-name template]
   (build-resume! {:conf-name conf-name :template template})))
