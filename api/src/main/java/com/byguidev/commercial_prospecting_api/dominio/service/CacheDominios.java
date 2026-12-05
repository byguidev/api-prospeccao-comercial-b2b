package com.byguidev.commercial_prospecting_api.dominio.service;

import com.byguidev.commercial_prospecting_api.dominio.model.Dominio;
import com.byguidev.commercial_prospecting_api.dominio.model.constant.TabelaDominio;
import com.byguidev.commercial_prospecting_api.dominio.repository.CnaeRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.DominioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MotivoRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.MunicipioRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.NaturezaRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.PaisRepository;
import com.byguidev.commercial_prospecting_api.dominio.repository.QualificacaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// tabelas de códigos inteiras em memória (RN04.3). são pequenas (a maior, municípios, tem ~5.570 linhas) e mudam
// pouco, então cada uma é lida do banco no máximo uma vez por prazo de validade
@Component
public class CacheDominios {
    // os códigos são numéricos e podem vir sem zero à esquerda: comparar o comprimento antes do texto dá a ordem numérica
    private static final Comparator<ItemDominio> POR_CODIGO = Comparator
            .comparingInt((ItemDominio i) -> i.codigoDescricao().codigo().length())
            .thenComparing(i -> i.codigoDescricao().codigo());

    private final CnaeRepository cnaeRepository;
    private final MunicipioRepository municipioRepository;
    private final NaturezaRepository naturezaRepository;
    private final QualificacaoRepository qualificacaoRepository;
    private final PaisRepository paisRepository;
    private final MotivoRepository motivoRepository;
    private final Duration validade;
    private final Clock relogio;
    private final Map<TabelaDominio, Guardada> guardadas = new ConcurrentHashMap<>();

    @Autowired
    public CacheDominios(CnaeRepository cnaeRepository, MunicipioRepository municipioRepository,
                         NaturezaRepository naturezaRepository, QualificacaoRepository qualificacaoRepository,
                         PaisRepository paisRepository, MotivoRepository motivoRepository,
                         DominiosProperties properties) {
        this(cnaeRepository, municipioRepository, naturezaRepository, qualificacaoRepository, paisRepository,
                motivoRepository, properties, Clock.systemUTC());
    }

    // o relógio é recebido para os testes poderem avançar o tempo sem esperar
    CacheDominios(CnaeRepository cnaeRepository, MunicipioRepository municipioRepository,
                  NaturezaRepository naturezaRepository, QualificacaoRepository qualificacaoRepository,
                  PaisRepository paisRepository, MotivoRepository motivoRepository,
                  DominiosProperties properties, Clock relogio) {
        this.cnaeRepository = cnaeRepository;
        this.municipioRepository = municipioRepository;
        this.naturezaRepository = naturezaRepository;
        this.qualificacaoRepository = qualificacaoRepository;
        this.paisRepository = paisRepository;
        this.motivoRepository = motivoRepository;
        this.validade = properties.cacheTtl();
        this.relogio = relogio;
    }

    // itens da tabela ordenados pelo código. dois pedidos com o cache vencido ao mesmo tempo leem o banco os dois,
    // o que é inofensivo (leitura de poucas linhas) e dispensa trava
    List<ItemDominio> itens(TabelaDominio tabela) {
        Instant agora = relogio.instant();
        Guardada atual = guardadas.get(tabela);
        if (atual != null && agora.isBefore(atual.validaAte())) {
            return atual.itens();
        }
        List<ItemDominio> itens = repositorio(tabela).findAll().stream()
                .map(ItemDominio::de)
                .sorted(POR_CODIGO)
                .toList();
        // tabela vazia é banco sem carga ou no meio dela (RN08.5): não é guardada, e a próxima consulta tenta de novo
        if (!itens.isEmpty()) {
            guardadas.put(tabela, new Guardada(itens, agora.plus(validade)));
        }
        return itens;
    }

    // código -> descrição de uma tabela inteira, para quem precisa de muitas descrições de uma vez (exportação do RF05)
    // sem consultar o banco no meio do que está fazendo. item sem descrição fica de fora, como no DescricoesDominio
    public Map<String, String> descricoes(TabelaDominio tabela) {
        Map<String, String> descricoes = new HashMap<>();
        for (ItemDominio item : itens(tabela)) {
            if (item.codigoDescricao().descricao() != null) {
                descricoes.putIfAbsent(item.codigoDescricao().codigo(), item.codigoDescricao().descricao());
            }
        }
        return descricoes;
    }

    // switch sem default: uma tabela nova no enum sem repositório aqui não compila
    private DominioRepository<? extends Dominio> repositorio(TabelaDominio tabela) {
        return switch (tabela) {
            case CNAES -> cnaeRepository;
            case MUNICIPIOS -> municipioRepository;
            case NATUREZAS -> naturezaRepository;
            case QUALIFICACOES -> qualificacaoRepository;
            case PAISES -> paisRepository;
            case MOTIVOS -> motivoRepository;
        };
    }

    private record Guardada(List<ItemDominio> itens, Instant validaAte) {
    }
}
