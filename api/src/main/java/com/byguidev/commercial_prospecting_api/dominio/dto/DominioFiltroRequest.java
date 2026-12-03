package com.byguidev.commercial_prospecting_api.dominio.dto;

import jakarta.validation.constraints.Size;

// filtro da listagem de uma tabela de códigos. busca em branco não filtra (RN04.2).
// não pode ter um campo chamado "tabela": o @ModelAttribute também liga as variáveis do caminho
public record DominioFiltroRequest(
    @Size(max = 100, message = "busca deve ter no máximo 100 caracteres")
    String busca
) {
}
