package com.abelium.inatrace.components.gis;

import com.abelium.inatrace.components.company.api.ApiPlot;
import com.abelium.inatrace.components.gis.api.ApiGisStatus;
import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ApiExternalPlotCoordinate;
import com.abelium.inatrace.components.integrations.NoopPlotGeometryProvider;
import com.abelium.inatrace.components.integrations.PlotGeometryProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba la traducción de una parcela externa al modelo de INATrace.
 *
 * <p>Es el único punto donde ocurre esa conversión, así que conviene tenerlo cubierto:
 * un error acá pone las parcelas en el sitio equivocado del mapa.
 */
class GisServiceTest {

	private ApiExternalPlot parcelaExterna(String id, String nombre, double... latLng) {

		ApiExternalPlot parcela = new ApiExternalPlot();
		parcela.setExternalId(id);
		parcela.setName(nombre);
		parcela.setSource("arcgis");

		for (int i = 0; i < latLng.length; i += 2) {
			parcela.getCoordinates().add(new ApiExternalPlotCoordinate(latLng[i], latLng[i + 1]));
		}

		return parcela;
	}

	private GisService servicioCon(List<ApiExternalPlot> parcelas) {
		return new GisService(new PlotGeometryProvider() {
			@Override
			public List<ApiExternalPlot> findPlotsByProducer(String producerCode) {
				return parcelas;
			}

			@Override
			public Optional<ApiExternalPlot> findPlotByExternalId(String externalId) {
				return parcelas.stream().findFirst();
			}

			@Override
			public String sourceName() {
				return "arcgis";
			}
		});
	}

	@Test
	@DisplayName("La parcela externa llega como parcela de INATrace, sin id y con su origen anotado")
	void traduceUnaParcelaExterna() {

		List<ApiPlot> parcelas = servicioCon(Collections.singletonList(
				parcelaExterna("77", "El Naranjo", 14.62, -90.51, 14.63, -90.52)))
				.findPlotsByProducer("A-123");

		assertThat(parcelas).hasSize(1);

		ApiPlot parcela = parcelas.get(0);
		assertThat(parcela.getId()).as("es una candidata, todavía no existe en INATrace").isNull();
		assertThat(parcela.getExternalId()).isEqualTo("77");
		assertThat(parcela.getPlotName()).isEqualTo("El Naranjo");
		assertThat(parcela.getCoordinates()).hasSize(2);
		assertThat(parcela.getCoordinates().get(0).getLatitude()).isEqualTo(14.62);
		assertThat(parcela.getCoordinates().get(0).getLongitude()).isEqualTo(-90.51);
	}

	@Test
	@DisplayName("Una parcela sin nombre legible se identifica por su código externo")
	void sinNombreUsaElIdentificador() {

		List<ApiPlot> parcelas = servicioCon(Collections.singletonList(
				parcelaExterna("123", null, 14.6, -90.5)))
				.findPlotsByProducer("A-1");

		assertThat(parcelas.get(0).getPlotName()).isEqualTo("GIS 123");
	}

	@Test
	@DisplayName("Varias parcelas se traducen conservando el orden")
	void traduceVariasParcelas() {

		List<ApiPlot> parcelas = servicioCon(Arrays.asList(
				parcelaExterna("1", "Primera", 14.1, -90.1),
				parcelaExterna("2", "Segunda", 14.2, -90.2)))
				.findPlotsByProducer("A-1");

		assertThat(parcelas).extracting(ApiPlot::getPlotName).containsExactly("Primera", "Segunda");
	}

	@Test
	@DisplayName("Sin integración activa, el estado lo dice y no se ofrece importar")
	void sinIntegracionElEstadoLoDice() {

		GisService servicio = new GisService(new NoopPlotGeometryProvider());
		ApiGisStatus estado = servicio.getStatus();

		assertThat(estado.getEnabled()).isFalse();
		assertThat(estado.getSource()).isEqualTo("none");
		assertThat(servicio.findPlotsByProducer("A-1")).isEmpty();
	}

	@Test
	@DisplayName("Con integración activa, el estado la nombra")
	void conIntegracionElEstadoLaNombra() {

		ApiGisStatus estado = servicioCon(Collections.emptyList()).getStatus();

		assertThat(estado.getEnabled()).isTrue();
		assertThat(estado.getSource()).isEqualTo("arcgis");
	}
}
