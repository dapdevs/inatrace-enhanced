package com.abelium.inatrace.components.producerlookup;

import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.gis.GisService;
import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ApiExternalPlotCoordinate;
import com.abelium.inatrace.components.integrations.ApiExternalProducer;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.NoopProducerLookup;
import com.abelium.inatrace.components.integrations.PlotGeometryProvider;
import com.abelium.inatrace.components.integrations.ProducerLookup;
import com.abelium.inatrace.components.producerlookup.api.ApiProducerCandidate;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.types.UserRole;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProducerLookupServiceTest {

	private final CustomUserDetails usuario = new CustomUserDetails(1L, "coop@inatrace.local", "Ana", "Coop", UserRole.USER);
	private ProducerLookup externo;
	private PlotGeometryProvider gis;
	private GisService gisService;
	private TypedQuery<Long> registrados;
	private ProducerLookupService servicio;

	@BeforeEach
	void setUp() {
		externo = mock(ProducerLookup.class);
		gis = mock(PlotGeometryProvider.class);
		gisService = mock(GisService.class);
		servicio = new ProducerLookupService(externo, gis, gisService);
		EntityManager em = mock(EntityManager.class);
		ReflectionTestUtils.setField(servicio, "em", em);
		@SuppressWarnings("unchecked")
		TypedQuery<Long> q = mock(TypedQuery.class);
		registrados = q;
		when(em.createQuery(anyString(), eq(Long.class))).thenReturn(q);
		when(q.setParameter(anyString(), any())).thenReturn(q);
		when(q.setMaxResults(anyInt())).thenReturn(q);
		when(q.getResultList()).thenReturn(List.of());
	}

	private static ApiExternalPlot parcela(String codigo, ApiExternalPlotCoordinate... puntos) {
		ApiExternalPlot p = new ApiExternalPlot();
		p.setExternalId(codigo);
		p.setName(codigo);
		p.setSizeHa(2.5);
		p.setCoordinates(List.of(puntos));
		return p;
	}

	private void existe() {
		ApiExternalProducer p = new ApiExternalProducer();
		p.setAffiliateCode("UP-0001");
		p.setSurname("López");
		p.setProductionUnitName("El Mirador");
		p.setCertifications(List.of("Rainforest Alliance"));
		p.setActive(true);
		when(externo.findByAffiliateCode("UP-0001")).thenReturn(Optional.of(p));
	}

	@Test
	@DisplayName("Las parcelas salen del GIS con el código de la unidad; sin nombre propio, llevan el de la finca")
	void parcelasDelGis() throws ApiException {
		existe();
		ApiExternalPlot sinNombre = parcela("P-2", new ApiExternalPlotCoordinate(14.6, -91.2));
		sinNombre.setName(null);
		when(gis.findPlotsByProducer("UP-0001")).thenReturn(List.of(parcela("P-1", new ApiExternalPlotCoordinate(15.5, -91.8)), sinNombre));

		ApiProducerCandidate c = servicio.find(" UP-0001 ", 10L, usuario);

		assertThat(c.getPlots()).extracting(p -> p.getPlotName()).containsExactly("P-1", "El Mirador");
		assertThat(c.getPlots()).extracting(p -> p.getExternalId()).containsExactly("P-1", "P-2");
		assertThat(c.getPlots().get(1).getCoordinates().get(0).getLatitude()).isEqualTo(14.6);
		assertThat(c.getPlots().get(0).getSize()).isEqualTo(2.5);
		assertThat(c.getPlots().get(0).getUnit()).isEqualTo("ha");
		assertThat(c.getPlots()).allSatisfy(p -> assertThat(p.getId()).isNull());
		assertThat(c.getPlotsUnavailable()).isFalse();
		assertThat(c.getCertifications()).containsExactly("Rainforest Alliance");
		assertThat(c.getUserCustomerId()).isNull();
	}

	@Test
	@DisplayName("Si el GIS falla, el productor llega igual y se avisa que faltan las parcelas")
	void gisCaido() throws ApiException {
		existe();
		when(gis.findPlotsByProducer("UP-0001")).thenThrow(new ExternalSourceException("arcgis", "caído", null));
		ApiProducerCandidate c = servicio.find("UP-0001", 10L, usuario);
		assertThat(c.getPlots()).isEmpty();
		assertThat(c.getPlotsUnavailable()).isTrue();
	}

	@Test
	@DisplayName("Avisa si la empresa ya lo tiene registrado")
	void yaRegistrado() throws ApiException {
		existe();
		when(registrados.getResultList()).thenReturn(List.of(73L));
		assertThat(servicio.find("UP-0001", 10L, usuario).getUserCustomerId()).isEqualTo(73L);
	}

	@Test
	@DisplayName("«No existe» y «no se pudo consultar» son respuestas distintas")
	void noExisteYFalla() {
		when(externo.findByAffiliateCode("UP-9999")).thenReturn(Optional.empty());
		when(externo.findByAffiliateCode("UP-0500")).thenThrow(new ExternalSourceException("coffee-search", "caído", null));
		assertThatThrownBy(() -> servicio.find("UP-9999", 10L, usuario))
				.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getApiStatus()).isEqualTo(ApiStatus.NOT_FOUND));
		assertThatThrownBy(() -> servicio.find("UP-0500", 10L, usuario))
				.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getApiStatus()).isEqualTo(ApiStatus.UPSTREAM_HTTP_ERROR));
	}

	@Test
	@DisplayName("Sin permiso, o con un código inválido, no se consulta a la institución")
	void noConsulta() throws ApiException {
		doThrow(new ApiException(ApiStatus.UNAUTHORIZED, "no")).when(gisService).autorizar("UP-0001", 20L, usuario);
		assertThatThrownBy(() -> servicio.find("UP-0001", 20L, usuario)).isInstanceOf(ApiException.class);
		for (String codigo : new String[] { null, " ", "..", "x".repeat(65) }) {
			assertThatThrownBy(() -> servicio.find(codigo, 10L, usuario))
					.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getApiStatus()).isEqualTo(ApiStatus.INVALID_REQUEST));
		}
		verify(externo, never()).findByAffiliateCode(any());
	}

	@Test
	@DisplayName("Sin integración, la instancia informa que no está disponible")
	void apagada() {
		assertThat(new ProducerLookupService(new NoopProducerLookup(), gis, gisService).getStatus().getEnabled()).isFalse();
	}
}
