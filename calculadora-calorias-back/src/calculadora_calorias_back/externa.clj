(ns calculadora-calorias-back.externa
  (:require [clj-http.client :as http-client]
            [cheshire.core :as json]))

(def chave-usda "yxsaAJvgNy0xK5fracv9Cect1czx6ODQSj8iCods")
(def chave-ninjas "RthAzapO4yiIhdrcZq2VjDLV810oYDl509ozuhpU")

(defn- chamar [url params headers]
  (-> (http-client/get url {:query-params params :headers headers})
      (:body)
      (json/parse-string true)))

(defn calorias-alimento [descricao quantidade]
  (let [resposta (chamar "https://api.nal.usda.gov/fdc/v1/foods/search"
                         {"api_key" chave-usda
                          "query" descricao
                          "pageSize" "1"}
                         {})
        nutrientes (-> resposta :foods first :foodNutrients)
        kcal-por-100g (->> nutrientes
                           (filter #(= "Energy" (:nutrientName %)))
                           (first)
                           :value)]
    (* kcal-por-100g (/ quantidade 100.0))))

(defn calorias-atividade [atividade duracao]
  (let [resposta (chamar "https://api.api-ninjas.com/v1/caloriesburned"
                         {"activity" atividade
                          "duration" (str duracao)}
                         {"X-Api-Key" chave-ninjas})]
    (->> resposta (map :total_calories) (reduce + 0))))