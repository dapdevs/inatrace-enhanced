package com.abelium.inatrace.components.conversion;

import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.db.entities.codebook.ConversionFactor;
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
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Los factores de conversión de una empresa son datos de esa empresa. Antes, sin indicar
 * empresa, cualquier sesión recibía los factores de todas.
 */
class ConversionAuthorizationTest {

	private final CustomUserDetails miembro = new CustomUserDetails(1L, "coop@inatrace.local", "Ana", "Coop", UserRole.USER);
	private final CustomUserDetails ajeno = new CustomUserDetails(2L, "otra@inatrace.local", "Beto", "Otra", UserRole.USER);
	private final CustomUserDetails regional = new CustomUserDetails(3L, "regional@inatrace.local", "Rita", "Regional", UserRole.REGIONAL_ADMIN);

	private ConversionService service;
	private EntityManager em;
	private TypedQuery<ConversionFactor> consulta;

	@BeforeEach
	void setUp() {
		service = new ConversionService();
		em = mock(EntityManager.class);
		ReflectionTestUtils.setField(service, "em", em);

		User u = mock(User.class);
		when(u.getId()).thenReturn(1L);
		CompanyUser cu = mock(CompanyUser.class);
		when(cu.getUser()).thenReturn(u);
		Company empresa = mock(Company.class);
		when(empresa.getUsers()).thenReturn(Set.of(cu));
		when(em.find(Company.class, 10L)).thenReturn(empresa);

		@SuppressWarnings("unchecked")
		TypedQuery<ConversionFactor> q = mock(TypedQuery.class);
		consulta = q;
		when(em.createQuery(anyString(), eq(ConversionFactor.class))).thenReturn(consulta);
		when(consulta.setParameter(anyString(), any())).thenReturn(consulta);
		when(consulta.getResultList()).thenReturn(List.of());
	}

	private String ultimaConsulta() {
		ArgumentCaptor<String> jpql = ArgumentCaptor.forClass(String.class);
		verify(em, atLeastOnce()).createQuery(jpql.capture(), eq(ConversionFactor.class));
		return jpql.getValue();
	}

	@Test
	@DisplayName("Sin empresa, un usuario común solo ve los factores generales")
	void usuarioComunSoloGenerales() throws ApiException {
		service.getConversionFactors(null, miembro);
		assertThat(ultimaConsulta()).contains("WHERE cf.company IS NULL ORDER").doesNotContain(" OR ");
	}

	@Test
	@DisplayName("Sin empresa, la administración ve todos los factores")
	void administracionVeTodo() throws ApiException {
		service.getConversionFactors(null, regional);
		assertThat(ultimaConsulta()).doesNotContain("WHERE");
	}

	@Test
	@DisplayName("Los factores de una empresa exigen pertenecer a ella")
	void empresaAjena() throws ApiException {
		assertThatThrownBy(() -> service.getConversionFactors(10L, ajeno)).isInstanceOf(ApiException.class);
		service.getConversionFactors(10L, miembro);
		assertThat(ultimaConsulta()).contains("cf.company.id = :companyId");
	}

	@Test
	@DisplayName("El cálculo con el factor de una empresa también exige pertenecer a ella")
	void estimacionEmpresaAjena() {
		assertThatThrownBy(() -> service.estimate(1L, 2L, new BigDecimal("100"), null, 10L, ajeno)).isInstanceOf(ApiException.class);
		verify(em, never()).createQuery(anyString(), eq(ConversionFactor.class));
	}
}
