(ns docs.config
  "Functional EDN configuration loader and schema validator for modules/docs."
  (:require [babashka.fs :as fs]
            [clojure.edn :as edn]))

(def ^:private conf-files
  {:readme         "readme.edn"
   :banner         "banner.edn"
   :header         "header.edn"
   :badges         "badges.edn"
   :social-status  "social-status.edn"
   :plugins        "plugins.edn"
   :activities     "activities.edn"
   :education      "education.edn"
   :skills         "skills.edn"
   :social-updates "social-updates.edn"
   :news           "news.edn"
   :resume         "resume.edn"
   :funding        "funding.edn"
   :faq            "faq.edn"
   :footer         "footer.edn"})

(defn load-edn
  "Read and parse an EDN file if it exists; returns nil otherwise."
  [path]
  (when (fs/exists? path)
    (edn/read-string (slurp (str path)))))

(defn load-all-confs
  "Load all EDN configuration modules from confs-dir into a map."
  ([] (load-all-confs "confs"))
  ([confs-dir]
   (into {}
         (keep (fn [[k fname]]
                 (when-let [data (load-edn (fs/path confs-dir fname))]
                   [k data])))
         conf-files)))

(defn validate-confs
  "Validate loaded EDN confs against required keys from modules/schemas/docs.edn.
   Returns {:valid? bool :errors [...]}."
  ([confs] (validate-confs confs "../schemas/docs.edn"))
  ([confs schema-path]
   (let [schema (load-edn schema-path)
         banner (:banner confs)
         header (:header confs)
         footer (:footer confs)
         activities (get-in confs [:activities :activities])
         errors (cond-> []
                  (nil? schema) (conj "Missing schema file modules/schemas/docs.edn")
                  (not (string? (:title banner))) (conj "banner.edn missing :title")
                  (not (string? (:image-path banner))) (conj "banner.edn missing :image-path")
                  (not (string? (:quote header))) (conj "header.edn missing :quote")
                  (not (sequential? (:links header))) (conj "header.edn missing :links vector")
                  (not (sequential? activities)) (conj "activities.edn missing :activities vector")
                  (not (string? (:quote footer))) (conj "footer.edn missing :quote")
                  (not (string? (:author footer))) (conj "footer.edn missing :author"))]
     {:valid? (empty? errors)
      :errors errors})))
