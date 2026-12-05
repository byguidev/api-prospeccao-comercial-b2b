package com.byguidev.commercial_prospecting_api.situacao.repository;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IndicesDeBuscaTest {
    // os testes rodam na pasta api; o script fica em data/scripts, na raiz do repositório
    private static final Path INDICES_SQL = Path.of("..", "data", "scripts", "indices.sql");

    // RN09.4: a lista da API é a dos CREATE INDEX do indices.sql. índice novo num lado e não no outro quebra o build
    @Test
    void listaDaApiEhADoIndicesSql() throws IOException {
        var criacao = Pattern.compile("CREATE INDEX IF NOT EXISTS (\\w+)", Pattern.CASE_INSENSITIVE)
                .matcher(Files.readString(INDICES_SQL, StandardCharsets.UTF_8));
        var noScript = new java.util.ArrayList<String>();
        while (criacao.find()) {
            noScript.add(criacao.group(1));
        }

        assertEquals(List.copyOf(noScript), IndicesDeBusca.ESPERADOS);
    }
}
