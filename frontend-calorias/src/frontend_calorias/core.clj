(ns frontend-calorias.core
  (:require [cheshire.core :as json]
            [clj-http.client :as http-client])
  (:gen-class))

(def api-url "http://localhost:3000")

(defn enviar-post [rota corpo]
  (try
    (let [resposta (http-client/post (str api-url rota)
                                     {:content-type :json
                                      :accept :json
                                      :throw-exceptions false
                                      :body (json/generate-string corpo)})]
      (json/parse-string (:body resposta) true))
    (catch Exception erro
      (println "Erro de conexao com o backend:" (.getMessage erro))
      nil)))

(defn enviar-get [rota params]
  (try
    (let [resposta (http-client/get (str api-url rota)
                                    {:query-params params
                                     :accept :json
                                     :throw-exceptions false})]
      (json/parse-string (:body resposta) true))
    (catch Exception erro
      (println "Erro de conexao com o backend:" (.getMessage erro))
      nil)))

(defn ler-texto [mensagem]
  (print mensagem)
  (flush)
  (read-line))

(defn ler-numero [mensagem]
  (try
    (Integer/parseInt (ler-texto mensagem))
    (catch Exception _
      (println "Formato numerico invalido.")
      nil)))

(defn ler-periodo []
  (let [periodo {"inicio" (not-empty (ler-texto "Data inicial (YYYY-MM-DD, deixe vazio para ignorar): "))
                 "fim"    (not-empty (ler-texto "Data final (YYYY-MM-DD, deixe vazio para ignorar): "))}]
    (into {} (filter (comp some? val) periodo))))

(defn cadastrar-usuario []
  (println "\n=== CADASTRAR USUARIO ===")
  (let [altura (ler-numero "Altura (cm): ")
        peso   (ler-numero "Peso (kg): ")
        idade  (ler-numero "Idade: ")
        sexo   (ler-texto "Sexo (M/F): ")]
    (when (every? some? [altura peso idade])
      (when (enviar-post "/usuario"
                         {:altura altura :peso peso :idade idade :sexo sexo})
        (println "Usuario cadastrado com sucesso.")))))

(defn consultar-usuario []
  (println "\n=== DADOS DO USUARIO ===")
  (if-let [usuario (enviar-get "/usuario" {})]
    (do
      (println "Altura:" (:altura usuario) "cm")
      (println "Peso:  " (:peso usuario) "kg")
      (println "Idade: " (:idade usuario) "anos")
      (println "Sexo:  " (:sexo usuario)))
    (println "Nenhum usuario cadastrado.")))

(defn registrar-alimento []
  (println "\n=== REGISTRAR ALIMENTO ===")
  (let [descricao (ler-texto "Descricao do alimento em ingles (ex: apple, banana): ")
        quantidade (ler-numero "Quantidade consumida (g): ")
        data (ler-texto "Data (YYYY-MM-DD): ")]
    (when (some? quantidade)
      (let [resposta (enviar-post "/alimentos"
                                  {:descricao descricao
                                   :quantidade quantidade
                                   :data data})]
        (cond
          (:erro resposta) (println "Erro:" (:erro resposta))
          resposta (println "Alimento registrado com sucesso."))))))

(defn registrar-atividade []
  (println "\n=== REGISTRAR ATIVIDADE ===")
  (let [descricao (ler-texto "Descricao da atividade em ingles (ex: running, walking): ")
        duracao (ler-numero "Duracao (minutos): ")
        data (ler-texto "Data (YYYY-MM-DD): ")]
    (when (some? duracao)
      (let [resposta (enviar-post "/atividades"
                                  {:descricao descricao
                                   :duracao duracao
                                   :data data})]
        (cond
          (:erro resposta) (println "Erro:" (:erro resposta))
          resposta (println "Atividade registrada com sucesso."))))))

(defn exibir-transacao [transacao]
  (let [sinal (cond
                (zero? (:calorias transacao)) ""
                (= "perda" (:tipo transacao)) "-"
                :else "+")
        medida (if (= "perda" (:tipo transacao))
                 (str (:duracao transacao) " min")
                 (str (:quantidade transacao) " g"))]
    (println (str "[" (:data transacao) "] "
                  (:descricao transacao) " (" medida ") "
                  sinal (:calorias transacao) " kcal"))))

(defn consultar-extrato []
  (println "\n=== EXTRATO DE TRANSACOES ===")
  (let [resposta (enviar-get "/extrato" (ler-periodo))
        transacoes (:transacoes resposta)]
    (if (seq transacoes)
      (reduce (fn [_ transacao]
                (exibir-transacao transacao))
              nil
              transacoes)
      (println "Nenhuma transacao encontrada."))))

(defn consultar-saldo []
  (println "\n=== SALDO DE CALORIAS ===")
  (when-let [resposta (enviar-get "/saldo" (ler-periodo))]
    (println "Saldo:" (:saldo resposta) "kcal")))

(defn exibir-menu []
  (println "\n=== CALCULADORA DE CALORIAS ===")
  (println "1. Cadastrar usuario")
  (println "2. Consultar usuario")
  (println "3. Registrar alimento")
  (println "4. Registrar atividade fisica")
  (println "5. Consultar extrato")
  (println "6. Consultar saldo")
  (println "7. Sair"))

(defn menu []
  (exibir-menu)
  (let [opcao (ler-texto "Escolha uma opcao: ")]
    (case opcao
      "1" (do (cadastrar-usuario) (recur))
      "2" (do (consultar-usuario) (recur))
      "3" (do (registrar-alimento) (recur))
      "4" (do (registrar-atividade) (recur))
      "5" (do (consultar-extrato) (recur))
      "6" (do (consultar-saldo) (recur))
      "7" (println "Saindo...")
      (do
        (println "Opcao invalida.")
        (recur)))))

(defn -main [& _]
  (println "Iniciando Calculadora de Calorias...")
  (menu))
