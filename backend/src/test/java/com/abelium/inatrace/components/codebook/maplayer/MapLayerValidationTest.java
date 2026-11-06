package com.abelium.inatrace.components.codebook.maplayer;

import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.codebook.maplayer.api.ApiMapLayer;
import com.abelium.inatrace.db.entities.codebook.MapLayer;
import com.abelium.inatrace.types.MapLayerType;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.types.UserRole;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Comprueba que el catálogo de capas rechaza las entradas que el mapa no podría dibujar.
 *
 * <p>Es la red de seguridad del requerimiento D4: si ANACAFÉ va a cargar sus propias fuentes
 * sin desarrollador, el error tiene que aparecer al guardar y no como un mapa en blanco.
 * No levanta la aplicación ni necesita base de datos.
 */
class MapLayerValidationTest {

	private static final CustomUserDetails ADMIN =
			new CustomUserDetails(1L, "admin@test.local", "Admin", "Test", UserRole.SYSTEM_ADMIN);

	private MapLayerService service;
	private EntityManager em;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		service = new MapLayerService();
		em = mock(EntityManager.class);
		ReflectionTestUtils.setField(service, "em", em);

		// El código está libre, salvo que una prueba diga lo contrario.
		TypedQuery<Long> countQuery = mock(TypedQuery.class);
		when(em.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
		when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
		when(countQuery.getSingleResult()).thenReturn(0L);
	}

	private ApiMapLayer capaValida() {
		ApiMapLayer capa = new ApiMapLayer();
		capa.setCode("FOREST_COVER");
		capa.setLabel("Cobertura forestal");
		capa.setType(MapLayerType.XYZ);
		capa.setUrl("https://ejemplo.org/{z}/{x}/{y}.png");
		return capa;
	}

	@Test
	@DisplayName("Una capa WMS sin nombre de capa se rechaza")
	void wmsSinNombreDeCapaSeRechaza() {
		ApiMapLayer capa = capaValida();
		capa.setType(MapLayerType.WMS);
		capa.setUrl("https://ejemplo.org/wms");
		capa.setLayerName(null);

		assertThatThrownBy(() -> service.createOrUpdateMapLayer(ADMIN, capa))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("Layer name is required");
	}

	@Test
	@DisplayName("Una plantilla XYZ sin marcadores de tesela se rechaza")
	void xyzSinPlantillaSeRechaza() {
		ApiMapLayer capa = capaValida();
		capa.setUrl("https://ejemplo.org/mapa.png");

		assertThatThrownBy(() -> service.createOrUpdateMapLayer(ADMIN, capa))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("tile template");
	}

	@Test
	@DisplayName("Una opacidad fuera de rango se rechaza")
	void opacidadFueraDeRangoSeRechaza() {
		ApiMapLayer capa = capaValida();
		capa.setOpacity(1.5);

		assertThatThrownBy(() -> service.createOrUpdateMapLayer(ADMIN, capa))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("between 0 and 1");
	}

	@Test
	@DisplayName("Una capa sin URL se rechaza")
	void sinUrlSeRechaza() {
		ApiMapLayer capa = capaValida();
		capa.setUrl("   ");

		assertThatThrownBy(() -> service.createOrUpdateMapLayer(ADMIN, capa))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("URL is required");
	}

	@Test
	@DisplayName("Un código repetido se rechaza al crear")
	@SuppressWarnings("unchecked")
	void codigoRepetidoSeRechaza() {
		TypedQuery<Long> countQuery = mock(TypedQuery.class);
		when(em.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
		when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
		when(countQuery.getSingleResult()).thenReturn(1L);

		assertThatThrownBy(() -> service.createOrUpdateMapLayer(ADMIN, capaValida()))
				.isInstanceOf(ApiException.class)
				.hasMessageContaining("already in use");
	}

	@Test
	@DisplayName("Una capa válida se guarda y recibe los valores por defecto")
	void capaValidaSeGuardaConDefectos() throws ApiException {
		service.createOrUpdateMapLayer(ADMIN, capaValida());

		ArgumentCaptor<MapLayer> captor = ArgumentCaptor.forClass(MapLayer.class);
		verify(em).persist(captor.capture());

		MapLayer guardada = captor.getValue();
		assertThat(guardada.getCode()).isEqualTo("FOREST_COVER");
		assertThat(guardada.getType()).isEqualTo(MapLayerType.XYZ);
		assertThat(guardada.getOpacity()).isEqualTo(1.0);
		assertThat(guardada.getEnabled()).isTrue();
		assertThat(guardada.getVisibleByDefault()).isFalse();
		assertThat(guardada.getSortOrder()).isZero();
	}
}
