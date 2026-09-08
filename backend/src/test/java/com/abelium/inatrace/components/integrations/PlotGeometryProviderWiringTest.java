package com.abelium.inatrace.components.integrations;

import com.abelium.inatrace.components.arcgis.ArcGisPlotGeometryProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba el contrato del patrón de integraciones para el proveedor de geometrías.
 *
 * <p>Misma red de seguridad que {@link ProducerLookupWiringTest}: el núcleo tiene que
 * funcionar con todas las integraciones apagadas, encender una no debe dejar dos
 * implementaciones, y una integración encendida a medias tiene que impedir el arranque
 * en vez de callar. No levanta la aplicación ni necesita base de datos.
 */
class PlotGeometryProviderWiringTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(NoopPlotGeometryProvider.class, ArcGisPlotGeometryProvider.class);

	@Test
	@DisplayName("Sin banderas, el núcleo arranca con la implementación por defecto")
	void porDefectoQuedaLaImplementacionNoop() {
		runner.run(context -> {
			assertThat(context).hasNotFailed();
			assertThat(context).hasSingleBean(PlotGeometryProvider.class);
			assertThat(context).hasSingleBean(NoopPlotGeometryProvider.class);
			assertThat(context).doesNotHaveBean(ArcGisPlotGeometryProvider.class);

			PlotGeometryProvider proveedor = context.getBean(PlotGeometryProvider.class);
			assertThat(proveedor.sourceName()).isEqualTo("none");
			assertThat(proveedor.findPlotsByProducer("CUALQUIERA")).isEmpty();
			assertThat(proveedor.findPlotByExternalId("1")).isEmpty();
		});
	}

	@Test
	@DisplayName("Con la bandera encendida y bien configurada, queda solo ArcGIS")
	void conLaBanderaEncendidaQuedaArcGis() {
		runner.withPropertyValues(
						"INATrace.integrations.arcgis.enabled=true",
						"INATrace.integrations.arcgis.baseURL=https://gis.ejemplo.org/server/rest/services/Parcelas/FeatureServer",
						"INATrace.integrations.arcgis.producerCodeField=CODIGO_PRODUCTOR")
				.run(context -> {
					assertThat(context).hasNotFailed();
					assertThat(context).hasSingleBean(PlotGeometryProvider.class);
					assertThat(context).hasSingleBean(ArcGisPlotGeometryProvider.class);
					assertThat(context).doesNotHaveBean(NoopPlotGeometryProvider.class);
					assertThat(context.getBean(PlotGeometryProvider.class).sourceName()).isEqualTo("arcgis");
				});
	}

	@Test
	@DisplayName("Encendida pero sin dirección del servicio, falla al arrancar en vez de callar")
	void encendidaSinUrlFallaAlArrancar() {
		runner.withPropertyValues(
						"INATrace.integrations.arcgis.enabled=true",
						"INATrace.integrations.arcgis.producerCodeField=CODIGO_PRODUCTOR")
				.run(context -> assertThat(context)
						.hasFailed()
						.getFailure()
						.hasStackTraceContaining("baseURL")
						.hasRootCauseInstanceOf(IllegalStateException.class));
	}

	@Test
	@DisplayName("Encendida pero sin saber qué campo mirar, falla al arrancar")
	void encendidaSinCampoDeProductorFallaAlArrancar() {
		runner.withPropertyValues(
						"INATrace.integrations.arcgis.enabled=true",
						"INATrace.integrations.arcgis.baseURL=https://gis.ejemplo.org/server/rest/services/Parcelas/FeatureServer")
				.run(context -> assertThat(context)
						.hasFailed()
						.getFailure()
						.hasStackTraceContaining("producerCodeField")
						.hasRootCauseInstanceOf(IllegalStateException.class));
	}
}
