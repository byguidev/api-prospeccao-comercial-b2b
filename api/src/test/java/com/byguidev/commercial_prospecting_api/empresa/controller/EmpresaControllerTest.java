package com.byguidev.commercial_prospecting_api.empresa.controller;

import com.byguidev.commercial_prospecting_api.empresa.model.Empresa;
import com.byguidev.commercial_prospecting_api.empresa.service.EmpresaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaControllerTest {
    @Mock
    EmpresaService service;

    @InjectMocks
    EmpresaController controller;

    @Test
    void getAllEmpresasDevolveListaDoService() {
        var empresas = List.of(new Empresa(), new Empresa());
        when(service.findAll()).thenReturn(empresas);

        assertEquals(empresas, controller.getAllEmpresas());
    }

    @Test
    void getEmpresaDevolveResultadoDoService() {
        var empresa = new Empresa();
        when(service.findById("12345678")).thenReturn(Optional.of(empresa));
        when(service.findById("00000000")).thenReturn(Optional.empty());

        assertSame(empresa, controller.getEmpresa("12345678").orElseThrow());
        assertTrue(controller.getEmpresa("00000000").isEmpty());
    }
}
