package com.byguidev.commercial_prospecting_api.situacao.model.constant;

// situação da última carga de dados (RN09.3). incompleta cobre a carga em andamento e a interrompida, que a próxima
// execução do carregar_banco.py retoma: o estado gravado no banco não distingue as duas (decisão 0006)
public enum SituacaoCarga {
    SEM_CARGA,
    INCOMPLETA,
    CONCLUIDA
}
