package com.abelium.inatrace.components.integrations;

import com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient;
import com.abelium.inatrace.components.coffeesearch.CoffeeSearchLotLookup;
import com.abelium.inatrace.components.coffeesearch.CoffeeSearchProducerLookup;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba el contrato del patrón de integraciones por institución.
 *
 * <p>Es la red de seguridad de la regla «una sola imagen de backend»: garantiza que el núcleo
 * funciona con todas las integraciones apagadas y que encender una no rompe el cableado.
 * No levanta la aplicación completa ni necesita base de datos.
 */
class ProducerLookupWiringTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(NoopProducerLookup.class, NoopLotLookup.class, CoffeeSearchClient.class,
					CoffeeSearchProducerLookup.class, CoffeeSearchLotLookup.class);

	@Test
	@DisplayName("Sin banderas, el núcleo arranca con la implementación por defecto")
	void porDefectoQuedaLaImplementacionNoop() {
		runner.run(context -> {
			assertThat(context).hasNotFailed();
			assertThat(context).hasSingleBean(ProducerLookup.class);
			assertThat(context).hasSingleBean(NoopProducerLookup.class);
			assertThat(context).doesNotHaveBean(CoffeeSearchProducerLookup.class);
			assertThat(context.getBean(ProducerLookup.class).sourceName()).isEqualTo("none");
			assertThat(context.getBean(LotLookup.class).sourceName()).isEqualTo("none");
			assertThat(context).doesNotHaveBean(CoffeeSearchClient.class);
		});
	}

	@Test
	@DisplayName("Con la bandera encendida y bien configurada, queda solo Coffee Search")
	void conLaBanderaEncendidaQuedaCoffeeSearch() {
		runner.withPropertyValues(
						"INATrace.integrations.coffeeSearch.enabled=true",
						"INATrace.integrations.coffeeSearch.baseURL=https://ejemplo.anacafe.org")
				.run(context -> {
					assertThat(context).hasNotFailed();
					assertThat(context).hasSingleBean(ProducerLookup.class);
					assertThat(context).hasSingleBean(CoffeeSearchProducerLookup.class);
					assertThat(context).doesNotHaveBean(NoopProducerLookup.class);
					assertThat(context.getBean(ProducerLookup.class).sourceName()).isEqualTo("coffee-search");
					assertThat(context.getBean(LotLookup.class).sourceName()).isEqualTo("coffee-search");
				});
	}

	@Test
	@DisplayName("Encendida pero sin configurar, falla al arrancar en vez de callar")
	void encendidaSinConfigurarFallaRuidosamente() {
		runner.withPropertyValues("INATrace.integrations.coffeeSearch.enabled=true")
				.run(context -> assertThat(context)
						.hasFailed()
						.getFailure()
						// Spring envuelve el error en un BeanCreationException, así que el
						// mensaje original vive en la causa: se busca en toda la traza.
						.hasStackTraceContaining("baseURL")
						.hasRootCauseInstanceOf(IllegalStateException.class));
	}
}
