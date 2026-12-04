package com.abelium.inatrace.components.coffeesearch;

import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ApiExternalProducer;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.types.Gender;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** El adaptador contra un servidor HTTP local que responde como la propuesta de APIs v0.1. */
class CoffeeSearchProducerLookupTest {

	private record Respuesta(int estado, String cuerpo) { }

	private static final String PRODUCTOR = """
			{"codigoAfiliado":"AF-0001","nombres":"María","apellidos":"López","genero":"F","departamento":"Huehuetenango",
			 "municipio":"La Libertad","telefono":null,"estado":"activo","actualizadoEn":"2026-12-01T15:30:00Z"}""";

	private HttpServer servidor;
	private final Map<String, Respuesta> respuestas = new HashMap<>();
	private final List<String> pedidos = new ArrayList<>();
	private final List<String> claves = new ArrayList<>();
	private CoffeeSearchProducerLookup consulta;

	@BeforeEach
	void setUp() throws Exception {
		servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		servidor.createContext("/", intercambio -> {
			String ruta = intercambio.getRequestURI().getRawPath();
			pedidos.add(ruta);
			claves.add(intercambio.getRequestHeaders().getFirst("X-API-Key"));
			Respuesta r = respuestas.getOrDefault(ruta, new Respuesta(404, "{\"codigo\":\"no_existe\"}"));
			byte[] datos = r.cuerpo().getBytes(StandardCharsets.UTF_8);
			intercambio.getResponseHeaders().set("Content-Type", "application/json");
			intercambio.sendResponseHeaders(r.estado(), datos.length);
			intercambio.getResponseBody().write(datos);
			intercambio.close();
		});
		servidor.start();
		consulta = new CoffeeSearchProducerLookup();
		ReflectionTestUtils.setField(consulta, "baseURL", "http://127.0.0.1:" + servidor.getAddress().getPort() + "/v1/");
		ReflectionTestUtils.setField(consulta, "apiKey", "clave-de-prueba");
	}

	@AfterEach
	void tearDown() {
		servidor.stop(0);
	}

	@Test
	@DisplayName("Trae al productor con las parcelas de sus unidades formalizadas")
	void productorConParcelas() {
		respuestas.put("/v1/productores/AF-0001", new Respuesta(200, PRODUCTOR));
		respuestas.put("/v1/productores/AF-0001/unidades-productivas", new Respuesta(200, """
				[{"codigo":"UP-1","codigoAfiliado":"AF-0001","nombre":"El Mirador","estado":"formalizada","numeroPlantas":18000,"organicaDesde":"2024-05-01",
				  "parcelas":[{"codigo":"UP-1-1","areaHa":4.7,"geometria":{"type":"Polygon","coordinates":[[[-91.87,15.51],[-91.86,15.51],[-91.86,15.52],[-91.87,15.51]]]}}]},
				 {"codigo":"UP-2","codigoAfiliado":"AF-0001","nombre":"La Vega","estado":"formalizada","numeroPlantas":900,
				  "parcelas":[{"codigo":"UP-2-1","areaHa":1.5,"geometria":{"type":"Point","coordinates":[-91.8,15.5]}},{"codigo":"UP-2-2","areaHa":0.5}]},
				 {"codigo":"UP-3","codigoAfiliado":"AF-0001","nombre":"En papeles","estado":"en_tramite","parcelas":[{"codigo":"UP-3-1","areaHa":1}]}]"""));

		ApiExternalProducer p = consulta.findByAffiliateCode(" AF-0001 ").orElseThrow();

		assertThat(p.getAffiliateCode()).isEqualTo("AF-0001");
		assertThat(p.getName()).isEqualTo("María");
		assertThat(p.getSurname()).isEqualTo("López");
		assertThat(p.getGender()).isEqualTo(Gender.FEMALE);
		assertThat(p.getCountryCode()).isEqualTo("GT");
		assertThat(p.getState()).isEqualTo("Huehuetenango");
		assertThat(p.getCity()).isEqualTo("La Libertad");
		assertThat(p.getPhone()).isNull();
		assertThat(p.getActive()).isTrue();
		assertThat(p.getPlots()).extracting(ApiExternalPlot::getExternalId).containsExactly("UP-1-1", "UP-2-1", "UP-2-2");
		assertThat(p.getPlots()).extracting(ApiExternalPlot::getName).containsExactly("El Mirador", "La Vega 1", "La Vega 2");
		// Las plantas son de la unidad: solo se asignan si tiene un único terreno.
		assertThat(p.getPlots()).extracting(ApiExternalPlot::getNumberOfPlants).containsExactly(18000, null, null);

		ApiExternalPlot mirador = p.getPlots().get(0);
		assertThat(mirador.getSizeHa()).isEqualTo(4.7);
		assertThat(mirador.getOrganicSince()).isEqualTo(LocalDate.of(2024, 5, 1));
		assertThat(mirador.getCoordinates()).hasSize(4);
		assertThat(mirador.getCoordinates().get(0).getLatitude()).isEqualTo(15.51);
		assertThat(mirador.getCoordinates().get(0).getLongitude()).isEqualTo(-91.87);
		assertThat(p.getPlots().get(1).getCoordinates()).hasSize(1);
		assertThat(p.getPlots().get(2).getCoordinates()).isEmpty();
		assertThat(claves).containsOnly("clave-de-prueba");
	}

	@Test
	@DisplayName("Un código que no existe responde vacío, sin error")
	void noExiste() {
		assertThat(consulta.findByAffiliateCode("AF-9999")).isEmpty();
		assertThat(consulta.findByAffiliateCode(" ")).isEmpty();
		assertThat(pedidos).containsExactly("/v1/productores/AF-9999");
	}

	@Test
	@DisplayName("De un productor inactivo no se piden las unidades")
	void inactivo() {
		respuestas.put("/v1/productores/AF-0002", new Respuesta(200, PRODUCTOR.replace("AF-0001", "AF-0002").replace("activo\"", "inactivo\"")));
		ApiExternalProducer p = consulta.findByAffiliateCode("AF-0002").orElseThrow();
		assertThat(p.getActive()).isFalse();
		assertThat(p.getPlots()).isEmpty();
		assertThat(pedidos).containsExactly("/v1/productores/AF-0002");
	}

	@Test
	@DisplayName("Una falla del servicio no se confunde con «no existe»")
	void fallas() {
		respuestas.put("/v1/productores/A", new Respuesta(500, "{}"));
		respuestas.put("/v1/productores/B", new Respuesta(401, "{}"));
		respuestas.put("/v1/productores/C", new Respuesta(200, "<html>"));
		respuestas.put("/v1/productores/D", new Respuesta(200, "{\"mensaje\":\"otra cosa\"}"));
		for (String codigo : List.of("A", "B", "C", "D")) {
			assertThatThrownBy(() -> consulta.findByAffiliateCode(codigo)).as(codigo).isInstanceOf(ExternalSourceException.class);
		}
		servidor.stop(0);
		assertThatThrownBy(() -> consulta.findByAffiliateCode("AF-0001")).isInstanceOf(ExternalSourceException.class);
	}

	@Test
	@DisplayName("El código viaja codificado: no puede cambiar la ruta consultada")
	void codigoCodificado() {
		assertThat(consulta.findByAffiliateCode("../lotes?x=1")).isEmpty();
		assertThat(pedidos).containsExactly("/v1/productores/..%2Flotes%3Fx=1");
	}
}
