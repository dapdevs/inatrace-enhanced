package com.abelium.inatrace.components.arcgis;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** Busca una parcela por su código contra un servicio local que imita la consulta de ArcGIS. */
class ArcGisPlotByCodeTest {

	private static final String DOS_TERRENOS = """
			{"features": [{"attributes": {"CODIGO": "UP-1"}, "geometry": {"rings": [
			  [[-90.50, 14.60], [-90.50, 14.61], [-90.49, 14.61], [-90.50, 14.60]],
			  [[-90.40, 14.60], [-90.40, 14.61], [-90.39, 14.61], [-90.40, 14.60]]]}}]}
			""";
	private static final String UNO_CON_NUMERAL = """
			{"features": [{"attributes": {"CODIGO": "LOTE#7"}, "geometry": {"x": -90.1, "y": 14.1}}]}
			""";

	private HttpServer servidor;
	private ArcGisPlotGeometryProvider provider;

	@BeforeEach
	void setUp() throws Exception {

		servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		servidor.createContext("/", consulta -> {
			String pedido = URLDecoder.decode(consulta.getRequestURI().getRawQuery(), StandardCharsets.UTF_8);
			String cuerpo = pedido.contains("CODIGO = 'UP-1'") ? DOS_TERRENOS
					: pedido.contains("CODIGO = 'LOTE#7'") ? UNO_CON_NUMERAL : "{\"features\": []}";
			byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
			consulta.getResponseHeaders().add("Content-Type", "application/json");
			consulta.sendResponseHeaders(200, bytes.length);
			consulta.getResponseBody().write(bytes);
			consulta.close();
		});
		servidor.start();

		provider = new ArcGisPlotGeometryProvider();
		ReflectionTestUtils.setField(provider, "baseURL", "http://127.0.0.1:" + servidor.getAddress().getPort());
		ReflectionTestUtils.setField(provider, "layerId", "0");
		ReflectionTestUtils.setField(provider, "plotIdField", "CODIGO");
	}

	@AfterEach
	void tearDown() {
		servidor.stop(0);
	}

	@Test
	@DisplayName("El código con número encuentra ese terreno, y el código solo, el primero")
	void encuentraCadaTerreno() {

		assertThat(provider.findPlotByExternalId("UP-1").orElseThrow().getCoordinates().get(0).getLongitude()).isEqualTo(-90.50);
		assertThat(provider.findPlotByExternalId("UP-1#2").orElseThrow().getCoordinates().get(0).getLongitude()).isEqualTo(-90.40);
		assertThat(provider.findPlotByExternalId("UP-1#3")).isEmpty();
	}

	@Test
	@DisplayName("Un código propio que ya termina en numeral y número también se encuentra")
	void codigoQueYaTraeNumeral() {
		assertThat(provider.findPlotByExternalId("LOTE#7").orElseThrow().getExternalId()).isEqualTo("LOTE#7");
	}
}
