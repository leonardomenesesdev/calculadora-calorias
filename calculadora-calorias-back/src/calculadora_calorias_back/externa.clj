(ns calculadora-calorias-back.externa
  (:require [clj-http.client :as http-client]
            [cheshire.core :as json]))

(def chave-usda "yxsaAJvgNy0xK5fracv9Cect1czx6ODQSj8iCods")
(def chave-ninjas "RthAzapO4yiIhdrcZq2VjDLV810oYDl509ozuhpU")

(def libras-por-kg 2.20462)

(defn kg-para-libras [peso-em-kg]
  (* peso-em-kg libras-por-kg))

(defn arredondar [valor]
  (/ (Math/round (* valor 100.0)) 100.0))

(defn- chamar [url params headers]
  (-> (http-client/get url {:query-params params :headers headers})
      (:body)
      (json/parse-string true)))

(defn calorias-alimento [descricao quantidade]
  (let [resposta (chamar "https://api.nal.usda.gov/fdc/v1/foods/search"
                         {"api_key" chave-usda
                          "query" descricao
                          "pageSize" "1"
                          "dataType" "Foundation,SR Legacy"}
                         {})
        nutrientes (-> resposta :foods first :foodNutrients)
        kcal-por-100g (->> nutrientes
                           (filter #(and (= "Energy" (:nutrientName %))
                                         (= "KCAL" (:unitName %))))
                           (first)
                           :value)]
    (when (some? kcal-por-100g)
      (arredondar (* kcal-por-100g (/ quantidade 100.0))))))

(defn calorias-atividade [atividade duracao peso-em-kg]
  (let [peso-em-libras (kg-para-libras peso-em-kg)
        resposta (chamar "https://api.api-ninjas.com/v1/caloriesburned"
                         {"activity" atividade
                          "duration" (str duracao)
                          "weight" (str peso-em-libras)}
                         {"X-Api-Key" chave-ninjas})]
    (when (seq resposta)
      (-> resposta
          first
          :total_calories
          arredondar))))
