(ns frontend-calorias.core-test
  (:require [clojure.test :refer :all]
            [frontend-calorias.core :refer :all]))

(deftest cadastrar-usuario-envia-dados-informados
  (let [requisicao (atom nil)
        respostas (atom ["175" "70" "25" "M"])]
    (with-redefs [read-line (fn []
                              (let [resposta (first @respostas)]
                                (swap! respostas rest)
                                resposta))
                  enviar-post (fn [rota corpo]
                               (reset! requisicao {:rota rota :corpo corpo})
                               {:status "ok"})]
      (with-out-str (cadastrar-usuario))
      (is (= {:rota "/usuario"
              :corpo {:altura 175 :peso 70 :idade 25 :sexo "M"}}
             @requisicao)))))

(deftest registrar-atividade-sem-enviar-peso
  (let [requisicao (atom nil)
        respostas (atom ["corrida" "30" "2026-06-11"])]
    (with-redefs [read-line (fn []
                              (let [resposta (first @respostas)]
                                (swap! respostas rest)
                                resposta))
                  enviar-post (fn [rota corpo]
                               (reset! requisicao {:rota rota :corpo corpo})
                               {:status "ok"})]
      (with-out-str (registrar-atividade))
      (is (= {:rota "/atividades"
             :corpo {:descricao "corrida"
                      :duracao 30
                      :data "2026-06-11"}}
             @requisicao)))))

(deftest informa-quando-atividade-nao-e-encontrada
  (let [respostas (atom ["corrida" "30" "2026-06-11"])
        saida (java.io.StringWriter.)]
    (with-redefs [read-line (fn []
                              (let [resposta (first @respostas)]
                                (swap! respostas rest)
                                resposta))
                  enviar-post (fn [_ _]
                               {:erro "Atividade nao encontrada."})]
      (binding [*out* saida]
        (registrar-atividade))
      (is (re-find #"Atividade nao encontrada" (str saida))))))

(deftest periodo-vazio-nao-envia-parametros
  (let [respostas (atom ["" ""])
        saida (java.io.StringWriter.)]
    (with-redefs [read-line (fn []
                              (let [resposta (first @respostas)]
                                (swap! respostas rest)
                                resposta))]
      (binding [*out* saida]
        (is (= {} (ler-periodo)))))))

(deftest exibe-zero-sem-sinal-negativo
  (is (re-find #" 0 kcal"
               (with-out-str
                 (exibir-transacao {:tipo "perda"
                                    :descricao "Corrida"
                                    :duracao 60
                                    :data "2026-06-10"
                                    :calorias 0})))))

(deftest menu-executa-opcao-e-sai
  (let [consultas (atom 0)
        respostas (atom ["2" "7"])]
    (with-redefs [read-line (fn []
                              (let [resposta (first @respostas)]
                                (swap! respostas rest)
                                resposta))
                  consultar-usuario (fn [] (swap! consultas inc))]
      (with-out-str (menu))
      (is (= 1 @consultas)))))

(deftest ler-numero-invalido-retorna-nil
  (with-redefs [read-line (constantly "abc")]
    (let [saida (java.io.StringWriter.)]
      (binding [*out* saida]
        (is (nil? (ler-numero "Numero: ")))))))
