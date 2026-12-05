package com.byguidev.commercial_prospecting_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.byguidev.commercial_prospecting_api.compartilhado.paginacao.PaginacaoProperties;
import com.byguidev.commercial_prospecting_api.dominio.service.DominiosProperties;
import com.byguidev.commercial_prospecting_api.estabelecimento.service.ExportacaoProperties;

@SpringBootApplication
@EnableConfigurationProperties({PaginacaoProperties.class, DominiosProperties.class, ExportacaoProperties.class})
public class CommercialProspectingApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(CommercialProspectingApiApplication.class, args);
	}

}
