# language: pt
Funcionalidade: Ordem de serviço do início ao fim
  A oficina abre a OS, e a saga coordena o diagnóstico, o orçamento, o estoque, a execução e o pagamento.
  Se algo falha antes do fim do serviço, o que já foi feito é desfeito na ordem inversa.

  Contexto:
    Dado que a equipe abriu uma OS para o veículo "ABC1A23" com o sintoma "Barulho ao frear"
    Então a OS fica "EM_DIAGNOSTICO"
    Quando o mecânico conclui o diagnóstico com um serviço de R$ 310,00
    Então o cliente recebe um orçamento de R$ 310,00
    E a OS fica "AGUARDANDO_APROVACAO"

  Cenário: Caminho feliz, da abertura à entrega
    Dado que o estoque tem as peças
    Quando o cliente aprova o orçamento
    Então a OS fica "APROVADA"
    Quando o mecânico inicia o serviço
    Então a OS fica "EM_EXECUCAO"
    Quando o mecânico finaliza o serviço
    Então o cliente recebe uma cobrança de R$ 310,00
    E a OS fica "AGUARDANDO_PAGAMENTO"
    Quando o pagamento é aprovado
    Então a OS fica "PAGA"
    E a saga termina "CONCLUIDA"
    Quando a equipe entrega o veículo
    Então a OS fica "ENTREGUE"
    E a nota fiscal é emitida
    E o histórico da OS é:
      | RECEBIDA             |
      | EM_DIAGNOSTICO       |
      | AGUARDANDO_APROVACAO |
      | APROVADA             |
      | EM_EXECUCAO          |
      | FINALIZADA           |
      | AGUARDANDO_PAGAMENTO |
      | PAGA                 |
      | ENTREGUE             |

  Cenário: Cliente recusa o orçamento
    Quando o cliente recusa o orçamento
    Então a saga desfaz, nesta ordem:
      | CancelarOrcamento   |
      | EncerrarDiagnostico |
    E a OS fica "CANCELADA"
    E a saga termina "COMPENSADA"

  Cenário: Falta peça e a compra é confirmada
    Dado que falta peça no estoque
    Quando o cliente aprova o orçamento
    Então a OS fica "AGUARDANDO_AQUISICAO"
    Quando o almoxarifado confirma a compra
    Então a OS fica "APROVADA"

  Cenário: Falta peça e a compra é recusada
    Dado que falta peça no estoque
    Quando o cliente aprova o orçamento
    Então a OS fica "AGUARDANDO_AQUISICAO"
    Quando o almoxarifado recusa a compra
    Então a saga desfaz, nesta ordem:
      | LiberarReservas     |
      | CancelarOrcamento   |
      | EncerrarDiagnostico |
    E a OS fica "CANCELADA"
    E a saga termina "COMPENSADA"

  Cenário: Equipe cancela no meio do serviço e devolve o veículo
    Dado que o estoque tem as peças
    Quando o cliente aprova o orçamento
    E o mecânico inicia o serviço
    E a equipe cancela a OS
    Então a saga desfaz, nesta ordem:
      | CancelarExecucao  |
      | LiberarReservas   |
      | CancelarOrcamento |
    E a OS fica "CANCELADA"
    Quando a equipe entrega o veículo
    Então a OS fica "DEVOLVIDO"

  Cenário: Pagamento recusado não desfaz o serviço pronto
    Dado que o estoque tem as peças
    Quando o cliente aprova o orçamento
    E o mecânico inicia o serviço
    E o mecânico finaliza o serviço
    E o pagamento é recusado
    Então a OS fica "AGUARDANDO_PAGAMENTO"
    E nada é desfeito
    E a equipe não consegue entregar o veículo
    E a equipe não consegue cancelar a OS
    Quando o pagamento é aprovado
    Então a OS fica "PAGA"
