package com.byguidev.commercial_prospecting_api.empresa.repository;

import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmpresaRepository extends JpaRepository<Empresa, String> {

    // consulta da empresa (RF02): pela chave primária, já com o simples, numa consulta só.
    // o atributo da chave é cnpjBasico, por isso o nome não termina em ById
    @EntityGraph(attributePaths = "simples")
    Optional<Empresa> findComSimplesByCnpjBasico(String cnpjBasico);
}
