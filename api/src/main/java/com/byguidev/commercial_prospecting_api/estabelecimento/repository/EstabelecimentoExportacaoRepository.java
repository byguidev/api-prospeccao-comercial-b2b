package com.byguidev.commercial_prospecting_api.estabelecimento.repository;

import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.function.Consumer;

// leituras da exportação em CSV (RF05), que o JpaSpecificationExecutor não cobre: a contagem limitada e o cursor.
// é um fragmento do EstabelecimentoRepository, então o Spring Data o liga à classe ...Impl
public interface EstabelecimentoExportacaoRepository {

    // true se mais de "limite" estabelecimentos atendem à especificação. lê no máximo limite + 1 chaves, sem contar
    // o total (RN05.3 e decisão 0005)
    boolean excedeLimite(Specification<Estabelecimento> spec, int limite);

    // entrega os estabelecimentos que atendem à especificação, na ordem pedida, em lotes de até "tamanhoLote".
    // lê com cursor do banco e descarta o que já foi entregue, para a memória não crescer com o resultado (RN05.4).
    // exige uma transação em andamento: sem ela o driver do PostgreSQL traz o resultado inteiro de uma vez
    void paraCadaLote(Specification<Estabelecimento> spec, Sort ordem, int tamanhoLote,
                      Consumer<List<Estabelecimento>> consumidor);
}
