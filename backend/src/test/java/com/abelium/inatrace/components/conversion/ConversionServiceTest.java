package com.abelium.inatrace.components.conversion;

import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.conversion.api.ApiConversionEstimate;
import com.abelium.inatrace.db.entities.codebook.ConversionFactor;
import com.abelium.inatrace.db.entities.codebook.MeasureUnitType;
import com.abelium.inatrace.db.entities.codebook.SemiProduct;
import com.abelium.inatrace.db.entities.company.Company;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Comprueba el cálculo de conversiones y rendimientos.
 *
 * <p>Es el punto donde una cifra mal calculada se convierte en una liquidación equivocada,
 * así que conviene tenerlo cubierto. No levanta la aplicación ni necesita base de datos.
 */
class ConversionServiceTest {

	private ConversionService service;
	private EntityManager em;

	@BeforeEach
	void setUp() {
		service = new ConversionService();
		em = mock(EntityManager.class);
		ReflectionTestUtils.setField(service, "em", em);
	}

	private ConversionFactor factor(String valor, Company empresa) {
		ConversionFactor cf = new ConversionFactor();
		cf.setInputSemiProduct(new SemiProduct());
		cf.setOutputSemiProduct(new SemiProduct());
		cf.setFactor(new BigDecimal(valor));
		cf.setCompany(empresa);
		return cf;
	}

	@SuppressWarnings("unchecked")
	private void devolviendo(List<ConversionFactor> factores) {
		TypedQuery<ConversionFactor> query = mock(TypedQuery.class);
		when(em.createQuery(anyString(), eq(ConversionFactor.class))).thenReturn(query);
		when(query.setParameter(anyString(), any())).thenReturn(query);
		when(query.getResultList()).thenReturn(factores);
	}

	@Test
	@DisplayName("De cien kilos de cereza con factor 0,20 se esperan veinte de pergamino")
	void calculaLaSalidaEsperada() throws ApiException {

		devolviendo(Collections.singletonList(factor("0.20", null)));

		ApiConversionEstimate e = service.estimate(1L, 2L, new BigDecimal("100"), null, null);

		assertThat(e.getFactor()).isEqualByComparingTo("0.20");
		assertThat(e.getExpectedOutputQuantity()).isEqualByComparingTo("20");
		assertThat(e.getActualOutputQuantity()).isNull();
		assertThat(e.getActualYield()).isNull();
		assertThat(e.getCompanySpecific()).isFalse();
	}

	@Test
	@DisplayName("Con la salida real se obtienen el rendimiento y la desviación respecto de lo esperado")
	void calculaRendimientoYDesviacion() throws ApiException {

		devolviendo(Collections.singletonList(factor("0.20", null)));

		ApiConversionEstimate e = service.estimate(1L, 2L,
				new BigDecimal("100"), new BigDecimal("18"), null);

		assertThat(e.getExpectedOutputQuantity()).isEqualByComparingTo("20");
		assertThat(e.getActualYield()).isEqualByComparingTo("0.18");
		// Salieron 18 de los 20 esperados: rindió un 90 % de lo previsto.
		assertThat(e.getPerformance()).isEqualByComparingTo("0.90");
	}

	@Test
	@DisplayName("El factor de la institución gana sobre el compartido")
	void elFactorDeLaInstitucionTienePrioridad() throws ApiException {

		Company anacafe = new Company();
		devolviendo(Arrays.asList(factor("0.20", null), factor("0.23", anacafe)));

		ApiConversionEstimate e = service.estimate(1L, 2L, new BigDecimal("100"), null, 7L);

		assertThat(e.getFactor()).isEqualByComparingTo("0.23");
		assertThat(e.getCompanySpecific()).isTrue();
		assertThat(e.getExpectedOutputQuantity()).isEqualByComparingTo("23");
	}

	@Test
	@DisplayName("Sin factor configurado se avisa, en vez de inventar un número")
	void sinFactorConfiguradoAvisa() {

		devolviendo(Collections.emptyList());

		assertThatThrownBy(() -> service.estimate(1L, 2L, new BigDecimal("100"), null, null))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("No conversion factor configured");
	}

	@Test
	@DisplayName("Una cantidad de entrada que no sea positiva se rechaza")
	void entradaNoPositivaSeRechaza() {

		devolviendo(Collections.singletonList(factor("0.20", null)));

		assertThatThrownBy(() -> service.estimate(1L, 2L, BigDecimal.ZERO, null, null))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("greater than zero");

		assertThatThrownBy(() -> service.estimate(1L, 2L, null, null, null))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("greater than zero");
	}

	@Test
	@DisplayName("Un rendimiento mejor de lo previsto se refleja por encima de uno")
	void rendimientoMejorDeLoPrevisto() throws ApiException {

		devolviendo(Collections.singletonList(factor("0.20", null)));

		ApiConversionEstimate e = service.estimate(1L, 2L,
				new BigDecimal("100"), new BigDecimal("22"), null);

		assertThat(e.getPerformance()).isEqualByComparingTo("1.10");
	}

	@Test
	@DisplayName("El factor es por peso: entra en quintales y sale en sacos de 69 kilos")
	void convierteEntreUnidadesDeDistintoPeso() throws ApiException {

		ConversionFactor cf = factor("0.20", null);
		cf.getInputSemiProduct().setMeasurementUnitType(new MeasureUnitType("QQ", "Quintal", new BigDecimal("46")));
		cf.getOutputSemiProduct().setMeasurementUnitType(new MeasureUnitType("BAG_69", "Saco", new BigDecimal("69")));
		devolviendo(Collections.singletonList(cf));

		// Entran 4600 kg y se esperan 920: 13,3333 sacos. Salieron 12, que son 828 kg.
		ApiConversionEstimate e = service.estimate(1L, 2L, new BigDecimal("100"), new BigDecimal("12"), null);

		assertThat(e.getExpectedOutputQuantity()).isEqualByComparingTo("13.3333");
		assertThat(e.getActualYield()).isEqualByComparingTo("0.18");
		assertThat(e.getPerformance()).isEqualByComparingTo("0.90");
	}

	@Test
	@DisplayName("Si falta el peso de una de las unidades, se calcula como si fueran la misma")
	void sinPesoNoConvierte() throws ApiException {

		ConversionFactor cf = factor("0.20", null);
		cf.getInputSemiProduct().setMeasurementUnitType(new MeasureUnitType("QQ", "Quintal", new BigDecimal("46")));
		cf.getOutputSemiProduct().setMeasurementUnitType(new MeasureUnitType("CAJA", "Caja", null));
		devolviendo(Collections.singletonList(cf));

		ApiConversionEstimate e = service.estimate(1L, 2L, new BigDecimal("100"), null, null);

		assertThat(e.getExpectedOutputQuantity()).isEqualByComparingTo("20");
	}
}
