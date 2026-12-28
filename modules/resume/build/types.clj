(ns types)

(defrecord ConfContext [conf-name template version resolved out-dir yaml-path])

(defrecord BuildResult [conf template version status output])

(defrecord CommandMeta [name doc args-spec])

(defn make-conf-context
  [{:keys [conf-name template version resolved out-dir yaml-path]}]
  (->ConfContext conf-name (or template "resume") version resolved out-dir yaml-path))

(defn make-build-result
  [{:keys [conf template version status output]}]
  (->BuildResult conf (or template "resume") version (or status "generated") output))
