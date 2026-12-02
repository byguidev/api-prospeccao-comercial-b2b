package com.byguidev.commercial_prospecting_api.empresa.controller;

import com.byguidev.commercial_prospecting_api.empresa.dto.EmpresaResponseDTO;
import com.byguidev.commercial_prospecting_api.empresa.service.EmpresaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpresaControllerTest {
    @Mock
    EmpresaService service;

    @InjectMocks
    EmpresaController controller;

    @Test
    void consultaPorCnpjBasicoRespondeOkComODtoDoService() {
        var dto = mock(EmpresaResponseDTO.class);
        when(service.consultarPorCnpjBasico("11222333")).thenReturn(dto);

        var resposta = controller.consultarPorCnpjBasico("11222333");

        assertEquals(HttpStatus.OK, resposta.getStatusCode());
        assertSame(dto, resposta.getBody());
    }
}
