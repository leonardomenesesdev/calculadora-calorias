(ns calculadora-calorias-back.externa-test
  (:require [cheshire.core :as json]
            [clj-http.client :as http-client]
            [clojure.test :refer :all]
            [calculadora-calorias-back.externa :as externa]))

(deftest converte-peso-de-kg-para-libras
  (is (= 154.3234 (externa/kg-para-libras 70))))

(deftest envia-peso-em-libras-para-api-ninjas
  (let [requisicao (atom nil)]
    (with-redefs [http-client/get
                  (fn [url opcoes]
                    (reset! requisicao {:url url :opcoes opcoes})
                    {:body (json/generate-string [{:total_calories 300}])})]
      (is (= 300.0 (externa/calorias-atividade "corrida" 30 70)))
      (is (= "154.3234"
             (get-in @requisicao [:opcoes :query-params "weight"]))))))

(deftest usa-apenas-primeiro-resultado-da-api-ninjas
  (with-redefs [http-client/get
                (fn [_ _]
                  {:body (json/generate-string [{:total_calories 300.126}
                                                {:total_calories 900}])})]
    (is (= 300.13 (externa/calorias-atividade "running" 30 70)))))

(deftest retorna-nil-quando-atividade-nao-e-encontrada
  (with-redefs [http-client/get
                (fn [_ _]
                  {:body (json/generate-string [])})]
    (is (nil? (externa/calorias-atividade "corrida" 30 70)))))

(deftest prioriza-alimentos-basicos-e-arredonda-calorias
  (let [requisicao (atom nil)]
    (with-redefs [http-client/get
                  (fn [_ opcoes]
                    (reset! requisicao opcoes)
                    {:body (json/generate-string
                            {:foods [{:foodNutrients
                                      [{:nutrientName "Energy"
                                        :unitName "KCAL"
                                        :value 89.1}]}]})})]
      (is (= 35.64 (externa/calorias-alimento "banana" 40)))
      (is (= "Foundation,SR Legacy"
             (get-in @requisicao [:query-params "dataType"]))))))

(deftest ignora-energia-em-quilojoules
  (with-redefs [http-client/get
                (fn [_ _]
                  {:body (json/generate-string
                          {:foods [{:foodNutrients
                                    [{:nutrientName "Energy"
                                      :unitName "KJ"
                                      :value 770}
                                     {:nutrientName "Energy"
                                      :unitName "KCAL"
                                      :value 184}]}]})})]
    (is (= 128.8 (externa/calorias-alimento "meat" 70)))))
