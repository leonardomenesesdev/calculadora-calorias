(ns calculadora-calorias-back.dominio)

(defn vazio? [valor]
  (or (nil? valor) (= "" valor)))

(defn no-periodo? [inicio fim transacao]
    (let [data (:data transacao)]
      (and (or (vazio? inicio) (<= (compare inicio data) 0))
           (or (vazio? fim) (>= (compare fim data) 0)))))

(defn extrato [transacoes inicio fim]
    (filter (partial no-periodo? inicio fim) transacoes))

(defn valor-com-sinal [transacao]
    (if (= "perda" (:tipo transacao))
      (- (:calorias transacao))
      (:calorias transacao)))

(defn saldo [transacoes inicio fim]
    (->> (extrato transacoes inicio fim)
         (map valor-com-sinal)
         (reduce + 0)
         (#(/ (Math/round (* % 100.0)) 100.0))))
