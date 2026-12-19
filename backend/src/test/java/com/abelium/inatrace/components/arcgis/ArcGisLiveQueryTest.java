package com.abelium.inatrace.components.arcgis;

import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Consulta un servicio ArcGIS público de verdad, de punta a punta.
 *
 * <p><b>Apagada por defecto</b>: depende de una red y de un servicio de terceros, así que no
 * puede formar parte de la batería que corre en cada cambio. Se ejecuta a mano cuando se
 * toca el adaptador:
 *
 * <pre>mvn test -Dtest=ArcGisLiveQueryTest -Darcgis.live=true</pre>
 *
 * <p>Usa el servidor de ejemplo de Esri con una capa de estados de EE. UU., porque es
 * público y estable. Lo que comprueba no es el dato en sí, sino que el adaptador arma bien
 * la consulta, entiende la respuesta y traduce la geometría.
 */
@EnabledIfSystemProperty(named = "arcgis.live", matches = "true")
class ArcGisLiveQueryTest {

	private static final String SAMPLE_SERVER =
			"https://sampleserver6.arcgisonline.com/arcgis/rest/services/Census/MapServer";

	private ArcGisPlotGeometryProvider proveedorApuntandoA(String campoDeCodigo) {

		ArcGisPlotGeometryProvider provider = new ArcGisPlotGeometryProvider();
		ReflectionTestUtils.setField(provider, "baseURL", SAMPLE_SERVER);
		ReflectionTestUtils.setField(provider, "layerId", "3");
		ReflectionTestUtils.setField(provider, "token", "");
		ReflectionTestUtils.setField(provider, "producerCodeField", campoDeCodigo);
		ReflectionTestUtils.setField(provider, "plotIdField", "OBJECTID");
		ReflectionTestUtils.setField(provider, "plotNameField", "STATE_NAME");
		return provider;
	}

	@Test
	@DisplayName("Contra un ArcGIS real, devuelve la geometría traducida")
	void consultaRealDevuelveGeometria() {

		List<ApiExternalPlot> parcelas =
				proveedorApuntandoA("STATE_ABBR").findPlotsByProducer("RI");

		assertThat(parcelas).isNotEmpty();

		ApiExternalPlot parcela = parcelas.get(0);
		assertThat(parcela.getSource()).isEqualTo("arcgis");
		assertThat(parcela.getName()).isEqualTo("Rhode Island 1");
		// Tres anillos en el servicio: el continente y sus islas, cada uno una parcela.
		assertThat(parcelas).hasSize(3);
		assertThat(parcela.getCoordinates()).isNotEmpty();

		// Rhode Island está en el hemisferio norte y al oeste de Greenwich. Si el adaptador
		// invirtiera longitud y latitud, estas dos comprobaciones fallarían.
		assertThat(parcela.getCoordinates().get(0).getLatitude()).isBetween(40.0, 43.0);
		assertThat(parcela.getCoordinates().get(0).getLongitude()).isBetween(-73.0, -70.0);
	}

	@Test
	@DisplayName("Un error de ArcGIS, que llega con HTTP 200, no se confunde con «sin resultados»")
	void unErrorDeArcGisNoSeConfundeConVacio() {

		// ArcGIS responde 200 con un objeto error cuando el campo no existe.
		assertThatThrownBy(() -> proveedorApuntandoA("CAMPO_QUE_NO_EXISTE").findPlotsByProducer("RI"))
				.isInstanceOf(ExternalSourceException.class);
	}
}
