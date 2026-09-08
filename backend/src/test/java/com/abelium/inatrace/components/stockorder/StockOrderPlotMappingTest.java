package com.abelium.inatrace.components.stockorder;

import com.abelium.inatrace.components.stockorder.api.ApiStockOrderPlot;
import com.abelium.inatrace.components.stockorder.mappers.StockOrderMapper;
import com.abelium.inatrace.db.entities.common.Plot;
import com.abelium.inatrace.db.entities.common.UserCustomer;
import com.abelium.inatrace.db.entities.stockorder.StockOrder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba cómo se expone el origen de un lote.
 *
 * <p>La relación entre un lote y sus parcelas es el eslabón que sostiene cualquier
 * declaración de origen, así que conviene que su traducción esté cubierta. No levanta la
 * aplicación ni necesita base de datos.
 */
class StockOrderPlotMappingTest {

	private Plot parcela(Long id, String nombre, String geoId) {
		Plot plot = new Plot();
		ReflectionTestUtils.setField(plot, "id", id);
		plot.setPlotName(nombre);
		plot.setGeoId(geoId);
		return plot;
	}

	@Test
	@DisplayName("Las parcelas del lote se exponen con su nombre y su GeoID")
	void exponeNombreYGeoId() {

		StockOrder lote = new StockOrder();
		lote.setPlots(new LinkedHashSet<>(Arrays.asList(
				parcela(1L, "El Naranjo", "geo-aaa"),
				parcela(2L, "La Cumbre", "geo-bbb"))));

		List<ApiStockOrderPlot> parcelas = StockOrderMapper.toApiStockOrderPlots(lote);

		assertThat(parcelas).hasSize(2);
		assertThat(parcelas).extracting(ApiStockOrderPlot::getPlotName)
				.containsExactly("El Naranjo", "La Cumbre");
		assertThat(parcelas).extracting(ApiStockOrderPlot::getGeoId)
				.containsExactly("geo-aaa", "geo-bbb");
	}

	@Test
	@DisplayName("El orden es estable por nombre, para que la lista no baile entre peticiones")
	void ordenEstablePorNombre() {

		StockOrder lote = new StockOrder();
		lote.setPlots(new LinkedHashSet<>(Arrays.asList(
				parcela(3L, "Zapote", null),
				parcela(1L, "Aguacate", null),
				parcela(2L, "Mango", null))));

		assertThat(StockOrderMapper.toApiStockOrderPlots(lote))
				.extracting(ApiStockOrderPlot::getPlotName)
				.containsExactly("Aguacate", "Mango", "Zapote");
	}

	@Test
	@DisplayName("Una parcela sin nombre no rompe el ordenamiento")
	void parcelaSinNombreNoRompe() {

		StockOrder lote = new StockOrder();
		lote.setPlots(new LinkedHashSet<>(Arrays.asList(
				parcela(1L, null, "geo-sin-nombre"),
				parcela(2L, "Aguacate", null))));

		assertThat(StockOrderMapper.toApiStockOrderPlots(lote))
				.extracting(ApiStockOrderPlot::getPlotName)
				.containsExactly("Aguacate", null);
	}

	@Test
	@DisplayName("Un lote sin origen declarado devuelve una lista vacía, no nulo")
	void loteSinOrigenDevuelveListaVacia() {

		assertThat(StockOrderMapper.toApiStockOrderPlots(new StockOrder())).isEmpty();
	}

	@Test
	@DisplayName("Una parcela recién creada arranca sin lotes y sin dueño")
	void parcelaNuevaNoTraeArrastres() {

		StockOrder lote = new StockOrder();
		assertThat(lote.getPlots()).isEmpty();

		Plot plot = parcela(9L, "Nueva", null);
		assertThat(plot.getFarmer()).isNull();

		UserCustomer productor = new UserCustomer();
		plot.setFarmer(productor);
		assertThat(plot.getFarmer()).isSameAs(productor);
	}
}
