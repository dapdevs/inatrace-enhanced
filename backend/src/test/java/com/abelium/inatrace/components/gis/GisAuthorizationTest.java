package com.abelium.inatrace.components.gis;

import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.PlotGeometryProvider;
import com.abelium.inatrace.db.entities.common.User;
import com.abelium.inatrace.db.entities.company.Company;
import com.abelium.inatrace.db.entities.company.CompanyUser;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.types.UserRole;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Consultar el GIS institucional exige pertenecer a la empresa desde la que se importa, y un
 * código de productor registrado en otra empresa no se puede consultar. Antes cualquier sesión
 * traía las parcelas de cualquier productor.
 */
class GisAuthorizationTest {

	private final CustomUserDetails miembro = new CustomUserDetails(1L, "coop@inatrace.local", "Ana", "Coop", UserRole.USER);
	private final CustomUserDetails ajeno = new CustomUserDetails(2L, "otra@inatrace.local", "Beto", "Otra", UserRole.USER);
	private final CustomUserDetails admin = new CustomUserDetails(3L, "admin@inatrace.local", "Admin", "Sistema", UserRole.SYSTEM_ADMIN);

	private EntityManager em;
	private TypedQuery<Long> empresasDelCodigo;
	private final List<String> consultados = new ArrayList<>();
	private GisService servicio;

	@BeforeEach
	void setUp() {
		servicio = new GisService(new PlotGeometryProvider() {
			@Override public String sourceName() { return "prueba"; }
			@Override public List<ApiExternalPlot> findPlotsByProducer(String producerCode) { consultados.add(producerCode); return List.of(); }
			@Override public Optional<ApiExternalPlot> findPlotByExternalId(String externalId) { return Optional.empty(); }
		});
		em = mock(EntityManager.class);
		ReflectionTestUtils.setField(servicio, "em", em);

		User u = mock(User.class);
		when(u.getId()).thenReturn(1L);
		CompanyUser cu = mock(CompanyUser.class);
		when(cu.getUser()).thenReturn(u);
		Company empresa = mock(Company.class);
		when(empresa.getUsers()).thenReturn(Set.of(cu));
		when(em.find(Company.class, 10L)).thenReturn(empresa);

		@SuppressWarnings("unchecked")
		TypedQuery<Long> q = mock(TypedQuery.class);
		empresasDelCodigo = q;
		when(em.createQuery(anyString(), eq(Long.class))).thenReturn(empresasDelCodigo);
		when(empresasDelCodigo.setParameter(anyString(), any())).thenReturn(empresasDelCodigo);
		when(empresasDelCodigo.getResultList()).thenReturn(List.of());
	}

	@Test
	@DisplayName("Quien no pertenece a la empresa no consulta el GIS")
	void ajenoNoConsulta() {
		assertThatThrownBy(() -> servicio.findPlotsByProducer("P-1", 10L, ajeno)).isInstanceOf(ApiException.class);
		assertThat(consultados).isEmpty();
	}

	@Test
	@DisplayName("Un código de productor de otra empresa no se consulta")
	void codigoDeOtraEmpresa() {
		when(empresasDelCodigo.getResultList()).thenReturn(List.of(20L));
		assertThatThrownBy(() -> servicio.findPlotsByProducer("P-1", 10L, miembro))
				.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getApiStatus()).isEqualTo(ApiStatus.UNAUTHORIZED));
		assertThat(consultados).isEmpty();
	}

	@Test
	@DisplayName("Un productor propio, o un código sin productor registrado (alta nueva), sí se consulta")
	void propioONuevo() throws ApiException {
		when(empresasDelCodigo.getResultList()).thenReturn(List.of(10L));
		servicio.findPlotsByProducer("P-1", 10L, miembro);
		when(empresasDelCodigo.getResultList()).thenReturn(List.of());
		servicio.findPlotsByProducer("P-NUEVO", 10L, miembro);
		assertThat(consultados).containsExactly("P-1", "P-NUEVO");
	}

	@Test
	@DisplayName("La administración del sistema consulta sin pertenecer a la empresa")
	void administracion() throws ApiException {
		servicio.findPlotsByProducer("P-1", 10L, admin);
		assertThat(consultados).containsExactly("P-1");
	}

	@Test
	@DisplayName("Sin empresa, o con una que no existe, la consulta se rechaza")
	void sinEmpresa() {
		assertThatThrownBy(() -> servicio.findPlotsByProducer("P-1", null, miembro)).isInstanceOf(ApiException.class);
		assertThatThrownBy(() -> servicio.findPlotsByProducer("P-1", 99L, miembro)).isInstanceOf(ApiException.class);
		assertThat(consultados).isEmpty();
	}
}
