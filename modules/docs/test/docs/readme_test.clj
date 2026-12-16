(ns docs.readme-test
  (:require [clojure.test :refer [deftest is testing]]
            [clojure.string :as str]
            [docs.config :as cfg]
            [docs.readme :as readme]))

(deftest docs-edn-and-readme-generation
  (let [confs (cfg/load-all-confs "confs")
        validation (cfg/validate-confs confs "../schemas/docs.edn")
        output (readme/build-readme confs)]
    (testing "all EDN configs load and pass schema validation"
      (is (:valid? validation))
      (is (empty? (:errors validation))))

    (testing "generated README contains expected configured sections and fixed asset paths"
      (is (str/includes? output "WHOISAREPO❓"))
      (is (str/includes? output "./modules/docs/assets/images/banner.png"))
      (is (str/includes? output "./modules/docs/assets/icons/clojure.svg"))
      (is (not (str/includes? output "./source/assets/")))
      (is (str/includes? output "Arepo, Pianist"))
      (is (str/includes? output "Arepo, Service")))

    (testing "enabled toggles in readme.edn can disable optional sections"
      (let [without-faq (readme/build-readme (assoc-in confs [:readme :enabled :faq] false))]
        (is (not (str/includes? without-faq "❓ FAQ")))))))
