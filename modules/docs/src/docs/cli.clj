(ns docs.cli
  "Babashka CLI entrypoint for modules/docs."
  (:require [docs.config :as cfg]
            [docs.readme :as readme]))

(defn -main [& args]
  (let [[cmd] args]
    (case cmd
      "build"
      (let [res (readme/write-readme!)]
        (println (format "Generated README: %s (%d bytes, %d configured sections)"
                         (:output res) (:bytes res) (:sections res))))

      "preview"
      (let [confs (cfg/load-all-confs "confs")]
        (println (readme/build-readme confs)))

      "validate"
      (let [confs (cfg/load-all-confs "confs")
            {:keys [valid? errors]} (cfg/validate-confs confs "../schemas/docs.edn")]
        (if valid?
          (println "PASS: All docs EDN configs valid against modules/schemas/docs.edn")
          (do
            (binding [*out* *err*]
              (println "FAIL:" errors))
            (System/exit 1))))

      (println "Usage: bb <readme:build|readme:preview|validate|test>"))))
