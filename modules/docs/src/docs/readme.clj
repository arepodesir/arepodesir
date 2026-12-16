(ns docs.readme
  "Functional README assembly pipeline configured via confs/readme.edn."
  (:require [babashka.fs :as fs]
            [docs.config :as cfg]
            [docs.markdown :as md]
            [docs.templates :as tpl]))

(def ^:private section-renderers
  {:base           (fn [confs] (tpl/render-base-comment (:readme confs)))
   :banner         (fn [confs] (tpl/render-banner (:banner confs)))
   :header         (fn [confs] (tpl/render-header (:header confs)))
   :badges         (fn [confs] (tpl/render-badges (:badges confs)))
   :social-status  (fn [confs] (tpl/render-social-status (:social-status confs)))
   :plugins        (fn [confs] (tpl/render-plugins (:plugins confs)))
   :activities     (fn [confs] (tpl/render-activities (:activities confs)))
   :education      (fn [confs] (tpl/render-education (:education confs)))
   :skills         (fn [confs] (tpl/render-skills (:skills confs)))
   :social-updates (fn [confs] (tpl/render-social-updates (:social-updates confs)))
   :news           (fn [confs] (tpl/render-news (:news confs)))
   :resume         (fn [confs] (tpl/render-resume (:resume confs)))
   :funding        (fn [confs] (tpl/render-funding (:funding confs)))
   :faq            (fn [confs] (tpl/render-faq (:faq confs)))
   :footer         (fn [confs] (tpl/render-footer (:footer confs)))})

(defn build-readme
  "Pure functional README builder driven by (:sections (:readme confs)) and (:enabled (:readme confs))."
  [confs]
  (let [readme-cfg (:readme confs)
        sections (or (:sections readme-cfg)
                     [:base :banner :header :badges :social-status :plugins
                      :activities :education :skills :social-updates :news
                      :resume :funding :faq :footer])
        enabled (:enabled readme-cfg {})]
    (->> sections
         (filter (fn [sec] (get enabled sec true)))
         (keep (fn [sec]
                 (when-let [render-fn (get section-renderers sec)]
                   (render-fn confs))))
         md/join-sections)))

(defn write-readme!
  "Load EDN confs, validate against schema, render README, and write to configured output path."
  ([] (write-readme! "confs" "../schemas/docs.edn"))
  ([confs-dir schema-path]
   (let [confs (cfg/load-all-confs confs-dir)
         {:keys [valid? errors]} (cfg/validate-confs confs schema-path)]
     (when-not valid?
       (throw (ex-info "Invalid docs EDN configuration" {:errors errors})))
     (let [content (build-readme confs)
           out-path (or (get-in confs [:readme :output]) "../../README.md")]
       (fs/create-dirs (fs/parent out-path))
       (spit (str out-path) (str content "\n"))
       {:output (str (fs/absolutize out-path))
        :bytes (count content)
        :sections (count (get-in confs [:readme :sections]))}))))
