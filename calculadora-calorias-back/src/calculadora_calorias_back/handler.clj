(ns calculadora-calorias-back.handler
  (:require [cheshire.core :as json]
            [compojure.core :refer [defroutes GET POST]]
            [compojure.route :as route]
            [ring.middleware.defaults :refer [api-defaults wrap-defaults]]
            [ring.middleware.json :refer [wrap-json-body]]
            [calculadora-calorias-back.db :as db]
            [calculadora-calorias-back.dominio :as dominio]
            [calculadora-calorias-back.externa :as externa]))


(defn como-json [conteudo & [status]]
  {:status (or status 200)
   :headers {"Content-Type" "application/json; charset=utf-8"}
   :body (json/generate-string conteudo)})

(defroutes app-routes
  (POST "/usuario" req
    (como-json (db/salvar-usuario (:body req)) 201))

  (GET "/usuario" []
    (como-json (db/usuario)))

  (POST "/alimentos" req
    (let [{:keys [descricao quantidade data]} (:body req)
          calorias (externa/calorias-alimento descricao quantidade)
          transacao {:tipo "ganho"
                     :descricao descricao
                     :quantidade quantidade
                     :data data
                     :calorias calorias}]
      (como-json (db/registrar-transacao transacao) 201)))

  (POST "/atividades" req
    (let [{:keys [descricao duracao data]} (:body req)
          calorias (externa/calorias-atividade descricao duracao)
          transacao {:tipo "perda"
                     :descricao descricao
                     :duracao duracao
                     :data data
                     :calorias calorias}]
      (como-json (db/registrar-transacao transacao) 201)))

  (GET "/extrato" {params :params}
    (como-json {:transacoes (dominio/extrato (db/transacoes)
                                             (:inicio params)
                                             (:fim params))}))

  (GET "/saldo" {params :params}
    (como-json {:saldo (dominio/saldo (db/transacoes)
                                      (:inicio params)
                                      (:fim params))}))

  (route/not-found (como-json {:erro "Rota nao encontrada"} 404)))

(def app
  (-> (wrap-defaults app-routes api-defaults)
      (wrap-json-body {:keywords? true})))
