(ns docs.markdown
  "Pure functional Markdown and HTML formatting helpers."
  (:require [clojure.string :as str]))

(defn html-img
  "Render an HTML <img> tag from an icon/image map."
  [{:keys [src height width alt]}]
  (str "<img src=\"" src "\""
       (when height (str " height=\"" height "\""))
       (when width (str " width=\"" width "\""))
       " alt=\"" (or alt "") "\"/>"))

(defn table
  "Render a Markdown table given columns [{:header :align}] and rows [[cell ...]]."
  [columns rows]
  (let [align-sep (fn [align]
                    (case align
                      :center ":---:"
                      :right "---:"
                      ":---"))
        header-line (str "| " (str/join " | " (map :header columns)) " |")
        sep-line    (str "| " (str/join " | " (map #(align-sep (:align %)) columns)) " |")
        body-lines  (map (fn [cells]
                           (str "| " (str/join " | " cells) " |"))
                         rows)]
    (str/join "\n" (concat [header-line sep-line] body-lines))))

(defn join-sections
  "Join non-blank Markdown sections with double newlines."
  [sections]
  (->> sections
       (remove str/blank?)
       (str/join "\n\n")))
