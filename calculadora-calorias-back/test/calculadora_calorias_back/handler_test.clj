(ns calculadora-calorias-back.handler-test
  (:require [cheshire.core :as json]
            [clojure.test :refer :all]
            [ring.mock.request :as mock]
            [calculadora-calorias-back.db :as db]
            [calculadora-calorias-back.dominio :as dominio]
            [calculadora-calorias-back.handler :refer [app]]))

(use-fixtures :each
  (fn [teste]
    (reset! db/estado {:usuario nil :transacoes '()})
    (teste)))

(deftest rotas-basicas
  (testing "consulta o usuario"
    (let [response (app (mock/request :get "/usuario"))]
      (is (= 200 (:status response)))
      (is (= "null" (:body response)))))

  (testing "retorna JSON para rota inexistente"
    (let [response (app (mock/request :get "/invalid"))]
      (is (= 404 (:status response)))
      (is (= {:erro "Rota nao encontrada"}
             (json/parse-string (:body response) true))))))

(deftest calcula-saldo-no-periodo
  (let [transacoes [{:tipo "ganho" :data "2026-06-01" :calorias 500}
                    {:tipo "perda" :data "2026-06-02" :calorias 200}
                    {:tipo "ganho" :data "2026-07-01" :calorias 1000}]]
    (is (= 300 (dominio/saldo transacoes "2026-06-01" "2026-06-30")))))
