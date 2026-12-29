package com.abelium.inatrace.components.coffeesearch;

import com.abelium.inatrace.components.integrations.ApiExternalLot;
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

/** El adaptador contra un servidor HTTP local que responde como la propuesta de APIs v0.2. */
class CoffeeSearchProducerLookupTest {

	private record Respuesta(int estado, String cuerpo) { }

	private static final String UNIDAD = """
			{"codigo":"UP-0001","nombre":"El Mirador","estado":"activa","departamento":"Huehuetenango","municipio":"La Libertad",
			 "areaTotalHa":4.7,"certificaciones":["Rainforest Alliance"," "],
			 "productor":{"tipo":"persona","nombres":"María","apellidos":"López","telefono":null,"correo":"maria@ejemplo.org"}}""";

	private HttpServer servidor;
	private final Map<String, Respuesta> respuestas = new HashMap<>();
	private final List<String> pedidos = new ArrayList<>();
	private final List<String> claves = new ArrayList<>();
	private CoffeeSearchProducerLookup consulta;
	private CoffeeSearchLotLookup lotes;

	@BeforeEach
	void setUp() throws Exception {
		servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		servidor.createContext("/", intercambio -> {
			String ruta = intercambio.getRequestURI().getRawPath();
			String consultado = intercambio.getRequestURI().getRawQuery();
			pedidos.add(consultado == null ? ruta : ruta + "?" + consultado);
			claves.add(intercambio.getRequestHeaders().getFirst("X-API-Key"));
			Respuesta r = respuestas.getOrDefault(pedidos.get(pedidos.size() - 1), new Respuesta(404, "{\"codigo\":\"no_existe\"}"));
			byte[] datos = r.cuerpo().getBytes(StandardCharsets.UTF_8);
			intercambio.getResponseHeaders().set("Content-Type", "application/json");
			intercambio.sendResponseHeaders(r.estado(), datos.length);
			intercambio.getResponseBody().write(datos);
			intercambio.close();
		});
		servidor.start();
		CoffeeSearchClient cliente = new CoffeeSearchClient();
		consulta = new CoffeeSearchProducerLookup(cliente);
		lotes = new CoffeeSearchLotLookup(cliente);
		ReflectionTestUtils.setField(cliente, "baseURL", "http://127.0.0.1:" + servidor.getAddress().getPort() + "/v1/");
		ReflectionTestUtils.setField(cliente, "apiKey", "clave-de-prueba");
	}

	@AfterEach
	void tearDown() {
		servidor.stop(0);
	}

	@Test
	@DisplayName("Trae al titular de una unidad productiva, con el código de la unidad")
	void titularDeLaUnidad() {
		respuestas.put("/v1/unidades-productivas/UP-0001", new Respuesta(200, UNIDAD));

		ApiExternalProducer p = consulta.findByAffiliateCode(" UP-0001 ").orElseThrow();

		assertThat(p.getAffiliateCode()).isEqualTo("UP-0001");
		assertThat(p.getName()).isEqualTo("María");
		assertThat(p.getSurname()).isEqualTo("López");
		assertThat(p.getGender()).isEqualTo(Gender.N_A);
		assertThat(p.getCountryCode()).isEqualTo("GT");
		assertThat(p.getState()).isEqualTo("Huehuetenango");
		assertThat(p.getCity()).isEqualTo("La Libertad");
		assertThat(p.getPhone()).isNull();
		assertThat(p.getEmail()).isEqualTo("maria@ejemplo.org");
		assertThat(p.getProductionUnitName()).isEqualTo("El Mirador");
		assertThat(p.getCertifications()).containsExactly("Rainforest Alliance");
		assertThat(p.getActive()).isTrue();
		assertThat(claves).containsOnly("clave-de-prueba");
	}

	@Test
	@DisplayName("Una organización llega solo con su razón social, y una unidad inactiva se informa")
	void organizacionInactiva() {
		respuestas.put("/v1/unidades-productivas/UP-0002", new Respuesta(200, """
				{"codigo":"UP-0002","nombre":"La Unión","estado":"inactiva","productor":{"tipo":"organizacion","apellidos":"Cooperativa La Unión, R.L."}}"""));
		ApiExternalProducer p = consulta.findByAffiliateCode("UP-0002").orElseThrow();
		assertThat(p.getName()).isNull();
		assertThat(p.getSurname()).isEqualTo("Cooperativa La Unión, R.L.");
		assertThat(p.getActive()).isFalse();
		assertThat(p.getCertifications()).isEmpty();
	}

	@Test
	@DisplayName("Un código que no existe responde vacío, sin error")
	void noExiste() {
		assertThat(consulta.findByAffiliateCode("UP-9999")).isEmpty();
		assertThat(consulta.findByAffiliateCode(" ")).isEmpty();
		assertThat(lotes.findByCode("LT-9999")).isEmpty();
		assertThat(lotes.findByCode(null)).isEmpty();
		assertThat(lotes.findAvailableByProducer(" ")).isEmpty();
		assertThat(pedidos).containsExactly("/v1/unidades-productivas/UP-9999", "/v1/lotes/LT-9999");
	}

	@Test
	@DisplayName("Una falla del servicio no se confunde con «no existe»")
	void fallas() {
		respuestas.put("/v1/unidades-productivas/A", new Respuesta(500, "{}"));
		respuestas.put("/v1/unidades-productivas/B", new Respuesta(401, "{}"));
		respuestas.put("/v1/unidades-productivas/C", new Respuesta(200, "<html>"));
		respuestas.put("/v1/unidades-productivas/D", new Respuesta(200, "{\"mensaje\":\"otra cosa\"}"));
		for (String codigo : List.of("A", "B", "C", "D")) {
			assertThatThrownBy(() -> consulta.findByAffiliateCode(codigo)).as(codigo).isInstanceOf(ExternalSourceException.class);
		}
		respuestas.put(lista("A", 1), new Respuesta(200, "{\"mensaje\":\"otra cosa\"}"));
		assertThatThrownBy(() -> lotes.findAvailableByProducer("A")).isInstanceOf(ExternalSourceException.class);
		servidor.stop(0);
		assertThatThrownBy(() -> consulta.findByAffiliateCode("UP-0001")).isInstanceOf(ExternalSourceException.class);
	}

	@Test
	@DisplayName("El código viaja codificado: no puede cambiar la ruta ni los parámetros consultados")
	void codigoCodificado() {
		assertThat(consulta.findByAffiliateCode("../lotes?x={1}")).isEmpty();
		assertThat(pedidos).containsExactly("/v1/unidades-productivas/..%2Flotes%3Fx%3D%7B1%7D");
		pedidos.clear();
		assertThat(lotes.findAvailableByProducer("A&estado=vendido")).isEmpty();
		assertThat(pedidos).singleElement().asString().endsWith("?estado=disponible&pagina=1&porPagina=200&unidadProductiva=A%26estado%3Dvendido");
	}

	@Test
	@DisplayName("Junta las páginas de lotes y descarta los que no están disponibles")
	void lotesDisponibles() {
		String lote = """
				{"codigo":"%s","unidadesProductivas":["UP-0001"],"estadoCafe":"pergamino","especie":"arabica","cantidad":25,"unidadMedida":"saco",
				 "kilosPorUnidad":69,"fechaProduccion":"2026-11-20","venceEl":"2027-02-28","estado":"%s"}""";
		respuestas.put(lista("UP-0001", 1), new Respuesta(200, "{\"datos\":[" + lote.formatted("LT-1", "disponible") + "," + lote.formatted("LT-2", "vendido") + "],\"pagina\":1,\"totalPaginas\":2}"));
		respuestas.put(lista("UP-0001", 2), new Respuesta(200, "{\"datos\":[{\"codigo\":\"LT-3\",\"estado\":\"DISPONIBLE\",\"estadoCafe\":\"tostado\"}],\"pagina\":2,\"totalPaginas\":2}"));

		List<ApiExternalLot> encontrados = lotes.findAvailableByProducer("UP-0001");

		assertThat(encontrados).extracting(ApiExternalLot::getCode).containsExactly("LT-1", "LT-3");
		ApiExternalLot l = encontrados.get(0);
		assertThat(l.getProducerCodes()).containsExactly("UP-0001");
		assertThat(l.getCoffeeState()).isEqualTo(ApiExternalLot.CoffeeState.PARCHMENT);
		assertThat(l.getSpecies()).isEqualTo("arabica");
		assertThat(l.totalKilos()).isEqualByComparingTo("1725");
		assertThat(l.getProductionDate()).isEqualTo(LocalDate.of(2026, 11, 20));
		assertThat(l.getExpiresOn()).isEqualTo(LocalDate.of(2027, 2, 28));
		// Un dato que falta o que no se conoce no se inventa.
		assertThat(encontrados.get(1).getCoffeeState()).isNull();
		assertThat(encontrados.get(1).totalKilos()).isNull();
	}

	/** Cada lista se pide con sus parámetros en el orden en que los arma el adaptador. */
	private String lista(String unidad, int pagina) {
		try {
			lotes.findAvailableByProducer(unidad);
		} catch (ExternalSourceException e) {
			// Solo interesa la dirección pedida.
		}
		String pedido = pedidos.get(pedidos.size() - 1);
		pedidos.clear();
		return pedido.replaceAll("([?&]pagina=)\\d+", "$1" + pagina);
	}
}
