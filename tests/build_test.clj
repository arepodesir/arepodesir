(ns build-test
  (:require [babashka.fs :as fs]
            [build :as b]
            [clojure.test :refer [deftest is testing]]
            [commands :as cmd]
            [utils :as u]))

(deftest paths-test
  (testing "root-dir and repo-root resolve to existing refactored directories"
    (is (fs/directory? u/root-dir))
    (is (fs/directory? u/repo-root))
    (is (fs/directory? u/confs-dir))
    (is (fs/directory? u/data-dir))
    (is (fs/directory? u/templates-dir))
    (is (fs/exists? (u/template-entry "resume")))))

(deftest normalize-conf-name-test
  (is (= "developer" (u/normalize-conf-name "developer")))
  (is (= "developer" (u/normalize-conf-name "developer.edn")))
  (is (= "developer" (u/normalize-conf-name "confs/developer.edn"))))

(deftest list-conf-names-test
  (let [confs (u/list-conf-names)]
    (is (vector? confs))
    (is (pos? (count confs)))
    (is (some #{"developer"} confs))
    (is (not (some #{"variables"} confs)))))

(deftest resolve-confs-test
  (let [all (u/list-conf-names)]
    (is (= all (cmd/resolve-confs [])))
    (is (= all (cmd/resolve-confs ["all"])))
    (is (= ["developer"] (cmd/resolve-confs ["developer"])))
    (is (= ["developer" "pianist"] (cmd/resolve-confs ["developer.edn" "confs/pianist.edn" "developer"])))))

(deftest resolve-refs-test
  (let [modules {:theme {:color {:accent "#fff"}}
                 :skills {:clj {:name "Clojure"} :ts {:name "TypeScript"}}
                 :contact {:email "a@b.c"}}
        conf {:theme :theme
              :skills [:clj :ts]
              :contact :contact
              :explicit [:skills :clj]}
        resolved (u/resolve-refs conf modules)]
    (is (= {:color {:accent "#fff"}} (:theme resolved)))
    (is (= [{:name "Clojure"} {:name "TypeScript"}] (:skills resolved)))
    (is (= {:email "a@b.c"} (:contact resolved)))
    (is (= {:name "Clojure"} (:explicit resolved)))))

(deftest prepare-context-test
  (let [ctx (b/prepare-context "developer" "resume")]
    (is (= "developer" (:conf-name ctx)))
    (is (= "resume" (:template ctx)))
    (is (re-matches #"v.*" (:version ctx)))
    (is (clojure.string/ends-with? (:yaml-path ctx) "/developer.yaml"))
    (is (map? (:resolved ctx)))))

(deftest progress-helpers-test
  (is (= "█████░░░░░" (u/progress-bar 5 10 10)))
  (is (= "██████████" (u/progress-bar 10 10 10)))
  (is (= "250ms" (u/format-duration 250)))
  (is (= "1.5s" (u/format-duration 1500))))

(deftest clean-dist-test
  (let [tmp (str (fs/create-temp-dir {:prefix "meta-clean-test-"}))
        sub (str tmp "/developer/v1.0")]
    (try
      (fs/create-dirs sub)
      (spit (str sub "/developer.pdf") "dummy")
      (spit (str tmp "/stray.txt") "dummy")
      (let [res (b/clean-dist! tmp)]
        (is (= 2 (:removed res)))
        (is (fs/directory? tmp))
        (is (empty? (fs/list-dir tmp))))
      (finally
        (fs/delete-tree tmp)))))
