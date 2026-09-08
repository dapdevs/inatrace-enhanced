package com.abelium.inatrace.components.arcgis;

import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
}
