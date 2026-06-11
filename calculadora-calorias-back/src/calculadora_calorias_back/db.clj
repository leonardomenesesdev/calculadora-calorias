(ns calculadora-calorias-back.db)

(def estado 
    (atom {:usuario nil
           :transacoes '()})
)


(defn salvar-usuario [usuario]
    (swap! estado assoc :usuario usuario))

(defn usuario []
   (:usuario @estado))

(defn registrar-transacao [transacao]
    (swap! estado update :transacoes conj transacao))

(defn transacoes []
    (:transacoes @estado))
