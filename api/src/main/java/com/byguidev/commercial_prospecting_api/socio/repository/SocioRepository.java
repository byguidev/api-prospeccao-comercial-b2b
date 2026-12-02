package com.byguidev.commercial_prospecting_api.socio.repository;

import com.byguidev.commercial_prospecting_api.socio.model.Socio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SocioRepository extends JpaRepository<Socio, Long> {

    // os sócios pertencem à empresa (RN03.1), então a busca é pelo cnpj básico, que tem índice (indices.sql).
    // s.empresa.cnpjBasico é a própria chave estrangeira: o hibernate não faz join com empresas.
    // o id desempata nomes iguais, para a ordem ser sempre a mesma
    @Query("select s from Socio s where s.empresa.cnpjBasico = :cnpjBasico order by s.nomeSocioRazaoSocial, s.id")
    List<Socio> listarPorCnpjBasico(String cnpjBasico);
}
