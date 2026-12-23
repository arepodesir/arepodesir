(ns commands
  (:require [build :as b]
            [utils :as u :refer [defcommand]]))

(defn resolve-confs
  "Resolves CLI conf arguments. Defaults to all confs when empty or 'all' is passed."
  [args]
  (let [raw (if (seq args) args ["all"])]
    (->> raw
         (mapcat (fn [a]
                   (if (= a "all")
                     (u/list-conf-names)
                     [(u/normalize-conf-name a)])))
         distinct
         vec)))

(defn- run-batch! [steps args]
  (let [{:keys [err-count]} (b/batch-build! (resolve-confs args) steps "resume")]
    (when (pos? err-count)
      (System/exit 1))))

(defcommand build
  "Build full resume pipeline (yaml -> pdf -> img -> html) for all or specified confs"
  [& args]
  (run-batch! b/all-steps args))

(defcommand yaml
  "Build YAML data for all or specified confs"
  [& args]
  (run-batch! [:yaml] args))

(defcommand pdf
  "Compile Typst PDF for all or specified confs"
  [& args]
  (run-batch! [:yaml :pdf] args))

(defcommand img
  "Render PNG images for all or specified confs"
  [& args]
  (run-batch! [:yaml :img] args))

(defcommand html
  "Export HTML for all or specified confs"
  [& args]
  (run-batch! [:yaml :html] args))

(defcommand clean
  "Clear all generated files from assets/pdfs"
  [& _]
  (b/clean-dist!))

(defcommand rebuild
  "Clean assets/pdfs and batch build resumes"
  [& args]
  (b/clean-dist!)
  (run-batch! b/all-steps args))

(defcommand list-confs
  "List all available resume configs"
  [& _]
  (let [confs (u/list-conf-names)]
    (println (format "Available resume configs (%d):" (count confs)))
    (doseq [c confs]
      (println " -" c))))

;; Legacy command aliases
(def yaml:data:build yaml)
(def typst:pdf:compile pdf)
(def typst:img:render img)
(def typst:html:export html)
(def resume:all:build build)
