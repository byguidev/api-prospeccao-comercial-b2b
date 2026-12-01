package com.byguidev.commercial_prospecting_api.estabelecimento.specification;

import com.byguidev.commercial_prospecting_api.empresa.model.constant.PorteEmpresa;
import com.byguidev.commercial_prospecting_api.estabelecimento.dto.EstabelecimentoFiltroRequest;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.Estabelecimento;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.MatrizFilial;
import com.byguidev.commercial_prospecting_api.estabelecimento.model.constant.SituacaoCadastral;
import com.byguidev.commercial_prospecting_api.simples.model.constant.OpcaoSN;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.Answers.RETURNS_MOCKS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// root com deep stubs devolve o mesmo Path para o mesmo caminho, então dá para conferir qual campo cada filtro usa.
// o cb devolve um Predicate (mock) em cada chamada, para a composição com "and" não descartar os filtros como nulos.
@ExtendWith(MockitoExtension.class)
class EstabelecimentoSpecificationTest {
    @Mock(answer = RETURNS_DEEP_STUBS)
    Root<Estabelecimento> root;

    @Mock
    CriteriaQuery<?> query;

    @Mock(answer = RETURNS_MOCKS)
    CriteriaBuilder cb;

    // monta o filtro só com os campos informados; os demais ficam nulos
    private static EstabelecimentoFiltroRequest filtro(Map<String, Object> campos) {
        try {
            RecordComponent[] componentes = EstabelecimentoFiltroRequest.class.getRecordComponents();
            Object[] valores = Arrays.stream(componentes).map(c -> campos.get(c.getName())).toArray();
            Class<?>[] tipos = Arrays.stream(componentes).map(RecordComponent::getType).toArray(Class<?>[]::new);
            return EstabelecimentoFiltroRequest.class.getDeclaredConstructor(tipos).newInstance(valores);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Predicate aplicar(EstabelecimentoFiltroRequest filtro) {
        return EstabelecimentoSpecification.comFiltros(filtro).toPredicate(root, query, cb);
    }

    // segue o caminho a partir do root, ex.: ["empresa", "porteEmpresa"] -> root.get("empresa").get("porteEmpresa")
    private Path<Object> caminho(List<String> partes) {
        Path<Object> path = root.get(partes.getFirst());
        for (String parte : partes.subList(1, partes.size())) {
            path = path.get(parte);
        }
        return path;
    }

    private Path<Double> capitalSocial() {
        return root.get("empresa").get("capitalSocial");
    }

    private Path<LocalDate> dataInicioAtividade() {
        return root.get("dataInicioAtividade");
    }

    @Test
    void semFiltrosAplicaApenasSituacaoAtiva() {
        Predicate ativa = mock(Predicate.class);
        when(cb.equal(root.get("situacaoCadastral"), SituacaoCadastral.ATIVA)).thenReturn(ativa);

        assertSame(ativa, aplicar(filtro(Map.of())));
        verify(cb, times(1)).equal(any(Expression.class), any(Object.class));
        verify(cb, never()).and(any(Expression.class), any(Expression.class));
    }

    static Stream<Arguments> filtrosDeIgualdade() {
        return Stream.of(
                Arguments.of("porteEmpresa", PorteEmpresa.MICROEMPRESA, List.of("empresa", "porteEmpresa")),
                Arguments.of("cnaeFiscalPrincipal", "6201501", List.of("cnaeFiscalPrincipal")),
                Arguments.of("uf", "SP", List.of("endereco", "uf")),
                Arguments.of("municipio", "7107", List.of("endereco", "municipio")),
                Arguments.of("situacaoCadastral", SituacaoCadastral.BAIXADA, List.of("situacaoCadastral")),
                Arguments.of("matrizFilial", MatrizFilial.FILIAL, List.of("identificadorMatrizFilial")),
                Arguments.of("opcaoMei", OpcaoSN.SIM, List.of("empresa", "simples", "opcaoMei")),
                Arguments.of("opcaoSimples", OpcaoSN.NAO, List.of("empresa", "simples", "opcaoSimples")),
                Arguments.of("naturezaJuridica", "2062", List.of("empresa", "naturezaJuridica"))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("filtrosDeIgualdade")
    void filtroDeIgualdadeComparaOCaminhoCerto(String campo, Object valor, List<String> partes) {
        aplicar(filtro(Map.of(campo, valor)));

        verify(cb).equal(caminho(partes), valor);
    }

    @Test
    void textoEmBrancoNaoFiltra() {
        aplicar(filtro(Map.of("cnaeFiscalPrincipal", "  ", "municipio", "  ", "naturezaJuridica", "  ")));

        // só sobra a situação ativa padrão
        verify(cb, times(1)).equal(any(Expression.class), any(Object.class));
    }

    @Test
    void cnaesSecundariosViramOrDeLikes() {
        Predicate primeiro = mock(Predicate.class);
        Predicate segundo = mock(Predicate.class);
        Path<String> coluna = root.get("cnaeFiscalSecundaria");
        when(cb.like(coluna, "%6201501%")).thenReturn(primeiro);
        when(cb.like(coluna, "%6202300%")).thenReturn(segundo);

        aplicar(filtro(Map.of("cnaeFiscalSecundaria", List.of("6201501", "6202300"))));

        // o array explícito escolhe a sobrecarga varargs, a mesma que a specification usa
        verify(cb).or(new Predicate[]{primeiro, segundo});
    }

    @Test
    void listaDeCnaesVaziaNaoFiltra() {
        aplicar(filtro(Map.of("cnaeFiscalSecundaria", List.of())));

        verify(cb, never()).like(any(), anyString());
    }

    @Test
    void capitalSocialComOsDoisExtremosUsaBetween() {
        aplicar(filtro(Map.of("capitalSocialDe", 100.0, "capitalSocialAte", 500.0)));

        verify(cb).between(capitalSocial(), 100.0, 500.0);
    }

    @Test
    void capitalSocialSoComInicioUsaMaiorOuIgual() {
        aplicar(filtro(Map.of("capitalSocialDe", 100.0)));

        verify(cb).greaterThanOrEqualTo(capitalSocial(), 100.0);
        verify(cb, never()).lessThanOrEqualTo(any(Expression.class), any(Double.class));
    }

    @Test
    void capitalSocialSoComFimUsaMenorOuIgual() {
        aplicar(filtro(Map.of("capitalSocialAte", 500.0)));

        verify(cb).lessThanOrEqualTo(capitalSocial(), 500.0);
        verify(cb, never()).greaterThanOrEqualTo(any(Expression.class), any(Double.class));
    }

    @Test
    void dataInicioAtividadeComOsDoisExtremosUsaBetween() {
        var de = LocalDate.of(2019, 1, 1);
        var ate = LocalDate.of(2020, 1, 1);

        aplicar(filtro(Map.of("dataInicioAtividadeDe", de, "dataInicioAtividadeAte", ate)));

        verify(cb).between(dataInicioAtividade(), de, ate);
    }

    @Test
    void dataInicioAtividadeSoComInicioUsaMaiorOuIgual() {
        var de = LocalDate.of(2019, 1, 1);

        aplicar(filtro(Map.of("dataInicioAtividadeDe", de)));

        verify(cb).greaterThanOrEqualTo(dataInicioAtividade(), de);
        verify(cb, never()).lessThanOrEqualTo(any(Expression.class), any(LocalDate.class));
    }

    @Test
    void dataInicioAtividadeSoComFimUsaMenorOuIgual() {
        var ate = LocalDate.of(2020, 1, 1);

        aplicar(filtro(Map.of("dataInicioAtividadeAte", ate)));

        verify(cb).lessThanOrEqualTo(dataInicioAtividade(), ate);
        verify(cb, never()).greaterThanOrEqualTo(any(Expression.class), any(LocalDate.class));
    }

    @Test
    void filtrosCombinadosSaoUnidosComAnd() {
        Predicate ativa = mock(Predicate.class);
        Predicate uf = mock(Predicate.class);
        Predicate combinado = mock(Predicate.class);
        when(cb.equal(root.get("situacaoCadastral"), SituacaoCadastral.ATIVA)).thenReturn(ativa);
        when(cb.equal(root.get("endereco").get("uf"), "SP")).thenReturn(uf);
        when(cb.and(uf, ativa)).thenReturn(combinado);

        assertSame(combinado, aplicar(filtro(Map.of("uf", "SP"))));
    }
}
