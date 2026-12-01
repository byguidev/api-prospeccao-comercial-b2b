package com.byguidev.commercial_prospecting_api.dominio.repository;

import com.byguidev.commercial_prospecting_api.dominio.model.Dominio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

// base dos repositórios das tabelas de domínio, todas com o código como chave
@NoRepositoryBean
public interface DominioRepository<T extends Dominio> extends JpaRepository<T, String> {
}
