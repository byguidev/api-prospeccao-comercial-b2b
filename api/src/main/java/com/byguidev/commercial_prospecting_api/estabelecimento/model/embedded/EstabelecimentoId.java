package com.byguidev.commercial_prospecting_api.estabelecimento.model.embedded;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Embeddable
@EqualsAndHashCode
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor

public class EstabelecimentoId implements Serializable {
    @Column(name="cnpj_basico",length=8)
    private String cnpjBasico;

    @Column(name="cnpj_ordem",length=4)
    private String cnpjOrdem;

    @Column(name="cnpj_dv",length=2)
    private String cnpjDv;

    // cnpj completo com a máscara oficial: 12.345.678/0001-95
    @Override
    public String toString() {
        // id incompleto (ex.: recém-instanciado) não tem como receber a máscara
        if (cnpjBasico == null || cnpjBasico.length() != 8) {
            return cnpjBasico + "/" + cnpjOrdem + "-" + cnpjDv;
        }
        return cnpjBasico.substring(0, 2) + "." + cnpjBasico.substring(2, 5) + "." + cnpjBasico.substring(5)
                + "/" + cnpjOrdem + "-" + cnpjDv;
    }
}