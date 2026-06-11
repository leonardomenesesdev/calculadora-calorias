(ns frontend-calorias.core-test
  (:require [clojure.test :refer :all]
            [frontend-calorias.core :refer :all]))

(deftest cadastrar-usuario
  (let [requisicao (atom nil)]
    (with-redefs [enviar-put (fn [rota corpo]
                              (reset! requisicao {:rota rota :corpo corpo})
                              {:status "ok"})]
      (with-out-str
        (-main "--comando" "cadastrar"
               "--altura" "175"
               "--peso" "70"
               "--idade" "25"
               "--sexo" "M"))
      (is (= {:rota "/usuario"
              :corpo {:altura 175 :peso 70 :idade 25 :sexo "M"}}
             @requisicao)))))

(deftest comando-invalido
  (let [saida (java.io.StringWriter.)]
    (binding [*err* saida]
      (-main "--comando" "desconhecido"))
    (is (re-find #"Comando invalido" (str saida)))))
