(ns utils
  (:require [babashka.fs :as fs]
            [babashka.process :as proc]
            [clojure.edn :as edn]
            [clojure.string :as str]
            [clojure.walk :as walk]))

(def root-dir
  (str (fs/canonicalize (fs/parent (fs/parent *file*)))))

(def repo-root
  (str (fs/canonicalize (fs/parent root-dir))))

(def confs-dir (str root-dir "/confs"))
(def data-dir (str root-dir "/data"))
(def dist-dir (str repo-root "/assets/pdfs"))
(def templates-dir (str root-dir "/templates"))

(defmacro defcommand
  "Defines a Babashka CLI command function with metadata and standard arg parsing."
  [sym doc-str params & body]
  `(defn ~(with-meta sym {:doc doc-str :command true})
     ~params
     ~@body))

(defn load-edn [path]
  (edn/read-string (slurp path)))

(defn normalize-conf-name
  "Normalizes a conf argument (e.g. 'developer', 'developer.edn', 'confs/developer.edn') to its base name."
  [s]
  (-> (str s)
      (str/replace #"^.*/" "")
      (str/replace #"\.edn$" "")))

(defn list-conf-names
  "Lists all available conf names in confs-dir."
  []
  (->> (fs/glob confs-dir "*.edn")
       (map #(fs/strip-ext (fs/file-name %)))
       (remove #(= % "variables"))
       sort
       vec))

(defn load-data-modules
  "Loads all .edn files from data-dir into a map keyed by filename keyword."
  []
  (into {}
        (for [f (fs/glob data-dir "*.edn")
              :let [k (keyword (fs/strip-ext (fs/file-name f)))]]
          [k (load-edn (str f))])))

(defn- resolve-keyword-ref
  "Resolves a keyword reference, supporting :module/key or top-level module key."
  [k parent-key data-modules]
  (if-let [ns-part (namespace k)]
    (get-in data-modules [(keyword ns-part) (keyword (name k))])
    (or (when parent-key (get-in data-modules [parent-key k]))
        (get data-modules k))))

(defn resolve-refs
  "Resolves keyword references, [module key] pairs, and ordered key-vector selections against data modules."
  [conf data-modules]
  (walk/postwalk
   (fn [node]
     (if (map? node)
       (into {}
             (map (fn [[k v]]
                    [k (cond
                         ;; Explicit [module key] pair
                         (and (vector? v) (= 2 (count v)) (every? keyword? v)
                              (contains? data-modules (first v)))
                         (get-in data-modules v)

                         ;; Vector of keyword references (supports :key or :module/key)
                         (and (vector? v) (seq v) (every? keyword? v)
                              (or (map? (get data-modules k))
                                  (some namespace v)))
                         (mapv #(or (resolve-keyword-ref % k data-modules) %) v)

                         ;; Single keyword reference
                         (and (keyword? v)
                              (some? (resolve-keyword-ref v k data-modules)))
                         (resolve-keyword-ref v k data-modules)

                         :else v)])
                  node))
       node))
   conf))

(defn conf-version [resolved]
  (str "v" (get-in resolved [:metadata :mach] "1.0")))

(defn sha256-short [s]
  (let [digest (.digest (java.security.MessageDigest/getInstance "SHA-256") (.getBytes s "UTF-8"))]
    (subs (apply str (map #(format "%02x" %) digest)) 0 8)))

(defn dist-conf-dir [conf-name version]
  (str dist-dir "/" conf-name "/" version))

(defn now-stamp []
  (.format (java.time.LocalDateTime/now)
           (java.time.format.DateTimeFormatter/ofPattern "yyyyMMdd-HHmmss")))

(defn template-entry [template-name]
  (str templates-dir "/" (or template-name "resume") "/index.typ"))

(defn run-typst!
  "Executes typst compile quietly, throwing ex-info with stderr on failure."
  [{:keys [yaml-path template out-path extra-args]}]
  (let [rel-yaml (str/replace yaml-path (str repo-root "/") "")
        args (concat ["typst" "compile" "--root" repo-root]
                     extra-args
                     ["--input" (str "data=" rel-yaml)
                      (template-entry template)
                      out-path])
        res (apply proc/sh {:dir repo-root} args)]
    (when-not (zero? (:exit res))
      (throw (ex-info (str "typst compile failed: " (str/trim (or (:err res) "")))
                      {:exit (:exit res)
                       :out (:out res)
                       :err (:err res)
                       :out-path out-path})))
    res))

;; --- CLI Progress & Formatting Helpers ---

(def ^:private ansi-enabled?
  (boolean (and (nil? (System/getenv "NO_COLOR"))
                (some? (System/console)))))

(defn color [code s]
  (if ansi-enabled?
    (str "\u001b[" code "m" s "\u001b[0m")
    (str s)))

(defn progress-bar
  "Renders an ASCII/Unicode progress bar of given width."
  [current total width]
  (let [ratio (if (pos? total) (min 1.0 (/ (double current) (double total))) 1.0)
        filled (int (Math/round (* ratio width)))
        empty (- width filled)]
    (str (apply str (repeat filled "█"))
         (apply str (repeat empty "░")))))

(defn format-duration
  "Formats milliseconds into a compact human-readable duration."
  [ms]
  (if (< ms 1000)
    (format "%dms" (long ms))
    (format "%.1fs" (/ (double ms) 1000.0))))
