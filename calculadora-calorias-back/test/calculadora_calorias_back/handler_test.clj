(ns calculadora-calorias-back.handler-test
  (:require [cheshire.core :as json]
            [clojure.test :refer :all]
            [ring.mock.request :as mock]
            [calculadora-calorias-back.db :as db]
            [calculadora-calorias-back.dominio :as dominio]
            [calculadora-calorias-back.externa :as externa]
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
    (is (= 300.0 (dominio/saldo transacoes "2026-06-01" "2026-06-30")))))

(deftest consulta-todas-transacoes-com-periodo-vazio
  (let [transacoes [{:tipo "ganho" :data "2026-06-01" :calorias 100.126}
                    {:tipo "perda" :data "2026-06-02" :calorias 20}]]
    (is (= transacoes (dominio/extrato transacoes "" "")))
    (is (= 80.13 (dominio/saldo transacoes "" "")))))

(deftest registra-atividade-com-peso-do-usuario
  (db/salvar-usuario {:altura 175 :peso 70 :idade 25 :sexo "M"})
  (let [consulta (atom nil)]
    (with-redefs [externa/calorias-atividade
                  (fn [descricao duracao peso-em-kg]
                    (reset! consulta {:descricao descricao
                                      :duracao duracao
                                      :peso-em-kg peso-em-kg})
                    300)]
      (let [response (app (-> (mock/request :post "/atividades")
                              (mock/json-body {:descricao "corrida"
                                               :duracao 30
                                               :data "2026-06-11"})))]
        (is (= 201 (:status response)))
        (is (= {:descricao "corrida" :duracao 30 :peso-em-kg 70}
               @consulta))))))

(deftest nao-registra-atividade-nao-encontrada
  (db/salvar-usuario {:altura 175 :peso 70 :idade 25 :sexo "M"})
  (with-redefs [externa/calorias-atividade (fn [_ _ _] nil)]
    (let [response (app (-> (mock/request :post "/atividades")
                            (mock/json-body {:descricao "corrida"
                                             :duracao 30
                                             :data "2026-06-11"})))]
      (is (= 422 (:status response)))
      (is (= {:erro "Atividade nao encontrada. Informe a atividade em ingles."}
             (json/parse-string (:body response) true)))
      (is (empty? (db/transacoes))))))

(deftest nao-registra-alimento-nao-encontrado
  (with-redefs [externa/calorias-alimento (fn [_ _] nil)]
    (let [response (app (-> (mock/request :post "/alimentos")
                            (mock/json-body {:descricao "unknown"
                                             :quantidade 50
                                             :data "2026-06-11"})))]
      (is (= 422 (:status response)))
      (is (= {:erro "Alimento nao encontrado. Informe o alimento em ingles."}
             (json/parse-string (:body response) true)))
      (is (empty? (db/transacoes))))))
