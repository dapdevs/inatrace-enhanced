package com.abelium.inatrace.components.arcgis;

import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba la traducción de una respuesta de ArcGIS al modelo neutro de parcela.
 *
 * <p>Los ejemplos reproducen la forma real de la respuesta de un servicio ArcGIS, incluido
 * el detalle de que los vértices llegan como [longitud, latitud] y de que los anillos
 * posteriores al primero son agujeros. No hace ninguna llamada de red.
 */
class ArcGisGeometryMappingTest {

	private final ObjectMapper mapper = new ObjectMapper();
	private ArcGisPlotGeometryProvider provider;

	@BeforeEach
	void setUp() {
		provider = new ArcGisPlotGeometryProvider();
		ReflectionTestUtils.setField(provider, "plotIdField", "OBJECTID");
		ReflectionTestUtils.setField(provider, "producerCodeField", "CODIGO_PRODUCTOR");
		ReflectionTestUtils.setField(provider, "plotNameField", "NOMBRE");
	}

	private JsonNode json(String texto) throws Exception {
		return mapper.readTree(texto);
	}

	@Test
	@DisplayName("Los vértices llegan como longitud y latitud, y se guardan al revés")
	void invierteElOrdenDeLosVertices() throws Exception {

		JsonNode respuesta = json("""
				{
				  "geometryType": "esriGeometryPolygon",
				  "features": [
				    {
				      "attributes": {"OBJECTID": 7, "CODIGO_PRODUCTOR": "A-123", "NOMBRE": "El Naranjo"},
				      "geometry": {"rings": [[
				        [-90.51, 14.62],
				        [-90.52, 14.63],
				        [-90.53, 14.61],
				        [-90.51, 14.62]
				      ]]}
				    }
				  ]
				}
				""");

		List<ApiExternalPlot> parcelas = provider.mapearParcelas(respuesta);

		assertThat(parcelas).hasSize(1);

		ApiExternalPlot parcela = parcelas.get(0);
		assertThat(parcela.getExternalId()).isEqualTo("7");
		assertThat(parcela.getProducerCode()).isEqualTo("A-123");
		assertThat(parcela.getName()).isEqualTo("El Naranjo");
		assertThat(parcela.getSource()).isEqualTo("arcgis");
		assertThat(parcela.getCoordinates()).hasSize(4);

		// El primer vértice del ejemplo es [-90.51, 14.62]: longitud primero.
		assertThat(parcela.getCoordinates().get(0).getLongitude()).isEqualTo(-90.51);
		assertThat(parcela.getCoordinates().get(0).getLatitude()).isEqualTo(14.62);
	}

	@Test
	@DisplayName("De una geometría con agujeros se conserva solo el contorno exterior")
	void descartaLosAnillosInteriores() throws Exception {

		JsonNode respuesta = json("""
				{
				  "features": [
				    {
				      "attributes": {"OBJECTID": 1, "CODIGO_PRODUCTOR": "B-1"},
				      "geometry": {"rings": [
				        [[-90.5, 14.6], [-90.6, 14.7], [-90.7, 14.5], [-90.5, 14.6]],
				        [[-90.55, 14.62], [-90.56, 14.63], [-90.57, 14.61], [-90.55, 14.62]]
				      ]}
				    }
				  ]
				}
				""");

		List<ApiExternalPlot> parcelas = provider.mapearParcelas(respuesta);

		assertThat(parcelas).hasSize(1);
		assertThat(parcelas.get(0).getCoordinates()).hasSize(4);
		assertThat(parcelas.get(0).getCoordinates().get(0).getLongitude()).isEqualTo(-90.5);
	}

	@Test
	@DisplayName("Una parcela sin geometría se devuelve igual, con la lista vacía")
	void toleraUnaParcelaSinGeometria() throws Exception {

		JsonNode respuesta = json("""
				{"features": [{"attributes": {"OBJECTID": 3, "CODIGO_PRODUCTOR": "C-9"}}]}
				""");

		List<ApiExternalPlot> parcelas = provider.mapearParcelas(respuesta);

		assertThat(parcelas).hasSize(1);
		assertThat(parcelas.get(0).getExternalId()).isEqualTo("3");
		assertThat(parcelas.get(0).getCoordinates()).isEmpty();
	}

	@Test
	@DisplayName("Una respuesta sin resultados devuelve una lista vacía")
	void respuestaSinResultados() throws Exception {
		assertThat(provider.mapearParcelas(json("{\"features\": []}"))).isEmpty();
		assertThat(provider.mapearParcelas(json("{}"))).isEmpty();
	}

	@Test
	@DisplayName("Un campo de nombre no configurado no rompe el mapeo")
	void sinCampoDeNombreNoRompe() throws Exception {

		ReflectionTestUtils.setField(provider, "plotNameField", "");

		List<ApiExternalPlot> parcelas = provider.mapearParcelas(json("""
				{"features": [{"attributes": {"OBJECTID": 5, "CODIGO_PRODUCTOR": "D-2"}, "geometry": {"rings": [[[-90.1, 14.1]]]}}]}
				"""));

		assertThat(parcelas).hasSize(1);
		assertThat(parcelas.get(0).getName()).isNull();
		assertThat(parcelas.get(0).getCoordinates()).hasSize(1);
	}

	private JsonNode conAnillos(String anillos) throws Exception {
		return json("{\"features\": [{\"attributes\": {\"OBJECTID\": \"UP-1\", \"CODIGO_PRODUCTOR\": \"E-1\", \"NOMBRE\": \"El Roble\", \"AREA\": 6.5},"
				+ " \"geometry\": {\"rings\": " + anillos + "}}]}");
	}

	private static final String OESTE = "[[-90.50, 14.60], [-90.50, 14.61], [-90.49, 14.61], [-90.49, 14.60], [-90.50, 14.60]]";
	private static final String ESTE = "[[-90.40, 14.60], [-90.40, 14.61], [-90.39, 14.61], [-90.39, 14.60], [-90.40, 14.60]]";
	/** Comparte todo un lado con OESTE. */
	private static final String VECINO = "[[-90.49, 14.60], [-90.49, 14.61], [-90.485, 14.605], [-90.49, 14.60]]";
	private static final String AGUJERO_OESTE = "[[-90.498, 14.602], [-90.492, 14.602], [-90.492, 14.608], [-90.498, 14.608], [-90.498, 14.602]]";
	private static final String ISLA = "[[-90.496, 14.604], [-90.496, 14.606], [-90.494, 14.606], [-90.494, 14.604], [-90.496, 14.604]]";

	@Test
	@DisplayName("Un polígono de varias partes da una parcela por terreno, cada una con su código")
	void separaLosTerrenos() throws Exception {

		ReflectionTestUtils.setField(provider, "plotAreaField", "AREA");
		List<ApiExternalPlot> parcelas = provider.mapearParcelas(conAnillos("[" + OESTE + "," + AGUJERO_OESTE + "," + ESTE + "]"));

		assertThat(parcelas).extracting(ApiExternalPlot::getExternalId).containsExactly("UP-1", "UP-1#2");
		assertThat(parcelas).extracting(ApiExternalPlot::getName).containsExactly("El Roble 1", "El Roble 2");
		assertThat(parcelas.get(0).getCoordinates().get(0).getLongitude()).isEqualTo(-90.50);
		assertThat(parcelas.get(1).getCoordinates().get(0).getLongitude()).isEqualTo(-90.40);
		// Las 6,5 ha son de las dos juntas: no se le atribuyen a ninguna.
		assertThat(parcelas).extracting(ApiExternalPlot::getSizeHa).containsOnlyNulls();
	}

	@Test
	@DisplayName("El agujero se reconoce por estar dentro, sin importar el orden ni el sentido de giro")
	void elAgujeroPuedeVenirPrimero() throws Exception {

		List<ApiExternalPlot> parcelas = provider.mapearParcelas(conAnillos("[" + AGUJERO_OESTE + "," + OESTE + "]"));

		assertThat(parcelas).hasSize(1);
		assertThat(parcelas.get(0).getExternalId()).isEqualTo("UP-1");
		assertThat(parcelas.get(0).getName()).isEqualTo("El Roble");
		assertThat(parcelas.get(0).getCoordinates().get(0).getLongitude()).isEqualTo(-90.50);
	}

	@Test
	@DisplayName("Dos terrenos que comparten un lado siguen siendo dos, y una isla dentro de un agujero también cuenta")
	void terrenosVecinosEIslas() throws Exception {

		assertThat(provider.mapearParcelas(conAnillos("[" + OESTE + "," + VECINO + "]"))).hasSize(2);
		assertThat(provider.mapearParcelas(conAnillos("[" + OESTE + "," + AGUJERO_OESTE + "," + ISLA + "]"))).hasSize(2);
	}

	@Test
	@DisplayName("Varios registros con el mismo código son parcelas distintas, cada una con su superficie")
	void variosRegistrosConElMismoCodigo() throws Exception {

		ReflectionTestUtils.setField(provider, "plotAreaField", "AREA");
		List<ApiExternalPlot> parcelas = provider.mapearParcelas(json("""
				{"features": [
				  {"attributes": {"OBJECTID": "UP-9", "AREA": 4.2}, "geometry": {"rings": [%s]}},
				  {"attributes": {"OBJECTID": "UP-9", "AREA": "1,5"}, "geometry": {"rings": [%s]}},
				  {"attributes": {"OBJECTID": "UP-8", "AREA": 0}, "geometry": {"rings": [%s]}}
				]}
				""".formatted(OESTE, ESTE, ISLA)));

		assertThat(parcelas).extracting(ApiExternalPlot::getExternalId).containsExactly("UP-9", "UP-9#2", "UP-8");
		assertThat(parcelas).extracting(ApiExternalPlot::getSizeHa).containsExactly(4.2, 1.5, null);
	}

	@Test
	@DisplayName("Un punto llega como una sola coordenada, y un multipunto como varias parcelas")
	void leePuntos() throws Exception {

		List<ApiExternalPlot> parcelas = provider.mapearParcelas(json("""
				{"geometryType": "esriGeometryPoint", "features": [
				  {"attributes": {"OBJECTID": 1}, "geometry": {"x": -90.5, "y": 14.6}},
				  {"attributes": {"OBJECTID": 2}, "geometry": {"points": [[-90.1, 14.1], [-90.2, 14.2]]}},
				  {"attributes": {"OBJECTID": 3}, "geometry": {"x": "NaN", "y": "NaN"}}
				]}
				"""));

		assertThat(parcelas).extracting(ApiExternalPlot::getExternalId).containsExactly("1", "2", "2#2", "3");
		assertThat(parcelas.get(0).getCoordinates()).hasSize(1);
		assertThat(parcelas.get(0).getCoordinates().get(0).getLatitude()).isEqualTo(14.6);
		assertThat(parcelas.get(0).getCoordinates().get(0).getLongitude()).isEqualTo(-90.5);
		assertThat(parcelas.get(3).getCoordinates()).isEmpty();
	}
}
