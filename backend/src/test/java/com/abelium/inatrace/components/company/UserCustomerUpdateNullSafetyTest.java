package com.abelium.inatrace.components.company;

import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.company.api.ApiAddress;
import com.abelium.inatrace.components.company.api.ApiUserCustomer;
import com.abelium.inatrace.components.company.api.ApiUserCustomerLocation;
import com.abelium.inatrace.components.product.api.ApiFarmInformation;
import com.abelium.inatrace.db.entities.common.Address;
import com.abelium.inatrace.db.entities.common.BankInformation;
import com.abelium.inatrace.db.entities.common.Country;
import com.abelium.inatrace.db.entities.common.FarmInformation;
import com.abelium.inatrace.db.entities.common.FarmPlantInformation;
import com.abelium.inatrace.db.entities.common.UserCustomer;
import com.abelium.inatrace.db.entities.common.UserCustomerLocation;
import com.abelium.inatrace.db.entities.company.Company;
import com.abelium.inatrace.db.entities.company.CompanyUser;
import com.abelium.inatrace.db.entities.common.User;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.types.Language;
import com.abelium.inatrace.types.UserCustomerType;
import com.abelium.inatrace.types.UserRole;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Hallazgo H16: actualizar un productor con partes en null (tal como las devuelve el GET)
 * lanzaba NullPointerException. Regla: lo que no viene no se toca; lo que viene, aunque esté
 * vacío, se aplica. No levanta la aplicación ni necesita base de datos.
 */
class UserCustomerUpdateNullSafetyTest {

	private CompanyService service;
	private EntityManager em;
	private TypedQuery<Long> referencias;
	private UserCustomer guardado;
	private final CustomUserDetails usuario = new CustomUserDetails(1L, "admin@inatrace.local", "Admin", "Demo", UserRole.SYSTEM_ADMIN);

	@BeforeEach
	void setUp() {
		service = new CompanyService();
		em = mock(EntityManager.class);
		ReflectionTestUtils.setField(service, "em", em);
		ReflectionTestUtils.setField(service, "companyApiTools", mock(CompanyApiTools.class));

		// Productor guardado con banco, finca, ubicación y un cultivo.
		User u = mock(User.class);
		when(u.getId()).thenReturn(1L);
		CompanyUser cu = mock(CompanyUser.class);
		when(cu.getUser()).thenReturn(u);
		Company empresa = mock(Company.class);
		when(empresa.getUsers()).thenReturn(Set.of(cu));

		guardado = new UserCustomer();
		guardado.setCompany(empresa);
		guardado.setType(UserCustomerType.FARMER);
		BankInformation banco = new BankInformation();
		banco.setBankName("Banrural");
		guardado.setBank(banco);
		FarmInformation finca = new FarmInformation();
		finca.setAreaUnit("ha");
		guardado.setFarm(finca);
		Country gt = new Country();
		Address dir = new Address();
		dir.setCity("Huehuetenango");
		dir.setCountry(gt);
		UserCustomerLocation ubicacion = new UserCustomerLocation();
		ubicacion.setAddress(dir);
		guardado.setUserCustomerLocation(ubicacion);
		guardado.setFarmPlantInformationList(new HashSet<>(Set.of(new FarmPlantInformation())));
		guardado.setAssociations(new HashSet<>());
		guardado.setCooperatives(new HashSet<>());
		guardado.setPlots(new HashSet<>());

		when(em.find(UserCustomer.class, 7L)).thenReturn(guardado);

		// Cuántos productores comparten la ubicación (69b55e0 del original): por defecto, solo este.
		@SuppressWarnings("unchecked")
		TypedQuery<Long> q = mock(TypedQuery.class);
		referencias = q;
		when(em.createQuery(anyString(), eq(Long.class))).thenReturn(referencias);
		when(referencias.setParameter(anyString(), any())).thenReturn(referencias);
		when(referencias.getSingleResult()).thenReturn(1L);
	}

	private ApiUserCustomer minimo() {
		ApiUserCustomer api = new ApiUserCustomer();
		api.setId(7L);
		api.setType(UserCustomerType.FARMER);
		api.setSurname("Pérez");
		// bank, farm, location, associations, cooperatives, plots, certifications y ownProducts: null
		return api;
	}

	@Test
	@DisplayName("Con banco, finca, ubicación y listas en null no falla y no borra lo guardado")
	void nullNoTocaLoGuardado() {
		assertThatCode(() -> service.updateUserCustomer(minimo(), usuario, Language.ES)).doesNotThrowAnyException();

		assertThat(guardado.getSurname()).isEqualTo("Pérez");
		assertThat(guardado.getBank().getBankName()).isEqualTo("Banrural");
		assertThat(guardado.getFarm().getAreaUnit()).isEqualTo("ha");
		assertThat(guardado.getUserCustomerLocation().getAddress().getCity()).isEqualTo("Huehuetenango");
		assertThat(guardado.getFarmPlantInformationList()).hasSize(1);
	}

	@Test
	@DisplayName("Una dirección con país en null conserva el país que tenía")
	void paisNullConservaElPais() throws ApiException {
		Country antes = guardado.getUserCustomerLocation().getAddress().getCountry();
		ApiUserCustomer api = minimo();
		ApiAddress dir = new ApiAddress();
		dir.setCity("Chiantla");
		ApiUserCustomerLocation ubicacion = new ApiUserCustomerLocation();
		ubicacion.setAddress(dir);
		api.setLocation(ubicacion);

		service.updateUserCustomer(api, usuario, Language.ES);

		assertThat(guardado.getUserCustomerLocation().getAddress().getCity()).isEqualTo("Chiantla");
		assertThat(guardado.getUserCustomerLocation().getAddress().getCountry()).isSameAs(antes);
		verify(em, never()).find(eq(Country.class), any());
	}

	@Test
	@DisplayName("Una lista de cultivos vacía quita todos (antes se ignoraba y quedaban)")
	void listaVaciaQuitaLosCultivos() throws ApiException {
		ApiUserCustomer api = minimo();
		ApiFarmInformation finca = new ApiFarmInformation();
		finca.setAreaUnit("mz");
		finca.setFarmPlantInformationList(new ArrayList<>());
		api.setFarm(finca);

		service.updateUserCustomer(api, usuario, Language.ES);

		assertThat(guardado.getFarm().getAreaUnit()).isEqualTo("mz");
		assertThat(guardado.getFarmPlantInformationList()).isEmpty();
	}

	@Test
	@DisplayName("Una ubicación compartida con otro productor se separa y conserva la dirección")
	void ubicacionCompartidaSeSepara() throws ApiException {
		UserCustomerLocation compartida = guardado.getUserCustomerLocation();
		when(referencias.getSingleResult()).thenReturn(2L);
		ApiUserCustomer api = minimo();
		ApiUserCustomerLocation ubicacion = new ApiUserCustomerLocation();
		ubicacion.setLatitude(14.1234567);
		api.setLocation(ubicacion); // sin dirección: se conserva la que tenía

		service.updateUserCustomer(api, usuario, Language.ES);

		assertThat(guardado.getUserCustomerLocation()).isNotSameAs(compartida);
		assertThat(guardado.getUserCustomerLocation().getLatitude()).isEqualTo(14.123457);
		assertThat(guardado.getUserCustomerLocation().getAddress().getCity()).isEqualTo("Huehuetenango");
		assertThat(compartida.getLatitude()).isNull(); // la del otro productor no cambia
		verify(em).persist(guardado.getUserCustomerLocation());
	}
}
