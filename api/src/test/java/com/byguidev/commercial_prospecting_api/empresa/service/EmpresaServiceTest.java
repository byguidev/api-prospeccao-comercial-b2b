package com.byguidev.commercial_prospecting_api.empresa.service;

import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.empresa.repository.EmpresaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {
    @Mock
    EmpresaRepository repository;

    @InjectMocks
    EmpresaService service;

    private static Empresa empresa(String cnpjBasico) {
        var empresa = new Empresa();
        empresa.setCnpjBasico(cnpjBasico);
        return empresa;
    }

    @Test
    void findByIdDevolveEmpresaDoRepositorio() {
        var empresa = empresa("12345678");
        when(repository.findById("12345678")).thenReturn(Optional.of(empresa));

        assertSame(empresa, service.findById("12345678").orElseThrow());
    }

    @Test
    void findByIdInexistenteDevolveVazio() {
        when(repository.findById("00000000")).thenReturn(Optional.empty());

        assertTrue(service.findById("00000000").isEmpty());
    }

    @Test
    void findAllDevolveListaDoRepositorio() {
        var empresas = List.of(empresa("11111111"), empresa("22222222"));
        when(repository.findAll()).thenReturn(empresas);

        assertEquals(empresas, service.findAll());
    }

    @Test
    void countDevolveTotalDoRepositorio() {
        when(repository.count()).thenReturn(42L);

        assertEquals(42L, service.count());
    }

    @Test
    void existsByIdDevolveRespostaDoRepositorio() {
        when(repository.existsById("12345678")).thenReturn(true);
        when(repository.existsById("00000000")).thenReturn(false);

        assertTrue(service.existsById("12345678"));
        assertFalse(service.existsById("00000000"));
    }
}
