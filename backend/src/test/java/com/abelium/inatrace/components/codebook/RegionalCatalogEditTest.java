package com.abelium.inatrace.components.codebook;

import com.abelium.inatrace.components.common.TokenService;
import com.abelium.inatrace.db.entities.codebook.CertificationType;
import com.abelium.inatrace.db.entities.codebook.ConversionFactor;
import com.abelium.inatrace.db.entities.codebook.MapLayer;
import com.abelium.inatrace.db.entities.codebook.SemiProduct;
import com.abelium.inatrace.db.entities.common.User;
import com.abelium.inatrace.db.entities.company.Company;
import com.abelium.inatrace.db.entities.company.CompanyUser;
import com.abelium.inatrace.support.AbstractMySqlIntegrationTest;
import com.abelium.inatrace.types.CompanyStatus;
import com.abelium.inatrace.types.CompanyUserRole;
import com.abelium.inatrace.types.MapLayerType;
import com.abelium.inatrace.types.UserRole;
import com.abelium.inatrace.types.UserStatus;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * H34: en las capas de mapa, los tipos de certificación y los factores de conversión (catálogos propios
 * de esta instalación) la administración regional puede crear pero no editar lo existente, como en los
 * catálogos del original; y un factor de empresa solo lo crea para una empresa en la que está inscrita.
 * Antes podía editar cualquiera y crear factores para empresas ajenas.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RegionalCatalogEditTest extends AbstractMySqlIntegrationTest {

	@Autowired private MockMvc mockMvc;
	@Autowired private EntityManager em;
	@Autowired private TokenService tokenService;

	@Value("${INATrace.auth.accessTokenCookieName}")
	private String accessCookieName;

	private Cookie regional;
	private Cookie sistema;
	private Long capaId;
	private Long selloId;
	private Long factorId;
	private Long entradaId;
	private Long salidaId;
	private Long empresaPropiaId;
	private Long empresaAjenaId;

	@BeforeEach
	void seed() {
		User regionalAdmin = user("regional-catalog@test.local", UserRole.REGIONAL_ADMIN);
		User systemAdmin = user("system-catalog@test.local", UserRole.SYSTEM_ADMIN);

		Company propia = company("Empresa de la regional");
		CompanyUser inscripcion = new CompanyUser();
		inscripcion.setUser(regionalAdmin);
		inscripcion.setCompany(propia);
		inscripcion.setRole(CompanyUserRole.COMPANY_USER);
		em.persist(inscripcion);
		propia.getUsers().add(inscripcion);
		empresaPropiaId = propia.getId();
		empresaAjenaId = company("Empresa ajena").getId();

		MapLayer capa = new MapLayer();
		capa.setCode("H34_CAPA");
		capa.setLabel("Capa original");
		capa.setType(MapLayerType.XYZ);
		capa.setUrl("https://ejemplo.org/{z}/{x}/{y}.png");
		capa.setOpacity(1.0);
		capa.setEnabled(true);
		capa.setVisibleByDefault(false);
		capa.setSortOrder(0);
		em.persist(capa);
		capaId = capa.getId();

		CertificationType sello = new CertificationType();
		sello.setCode("H34_SELLO");
		sello.setLabel("Sello original");
		sello.setEnabled(true);
		sello.setSortOrder(0);
		em.persist(sello);
		selloId = sello.getId();

		SemiProduct entrada = semiProduct("H34 entrada");
		SemiProduct salida = semiProduct("H34 salida");
		entradaId = entrada.getId();
		salidaId = salida.getId();
		ConversionFactor factor = new ConversionFactor();
		factor.setInputSemiProduct(entrada);
		factor.setOutputSemiProduct(salida);
		factor.setFactor(BigDecimal.valueOf(0.2));
		factor.setEnabled(true);
		em.persist(factor);
		factorId = factor.getId();

		regional = new Cookie(accessCookieName, tokenService.createAccessToken(regionalAdmin));
		sistema = new Cookie(accessCookieName, tokenService.createAccessToken(systemAdmin));
		em.flush();
		em.clear();
	}

	@Test
	void laRegionalNoEditaLoExistente() throws Exception {
		assertRechazado(guardar(regional, "/api/chain/map-layer", capa(capaId, "Capa editada")));
		assertRechazado(guardar(regional, "/api/chain/certification-type", sello(selloId, "Sello editado")));
		assertRechazado(guardar(regional, "/api/chain/conversion/factors", factor(factorId, null)));

		em.flush();
		em.clear();
		assertEquals("Capa original", em.find(MapLayer.class, capaId).getLabel());
		assertEquals("Sello original", em.find(CertificationType.class, selloId).getLabel());
		assertEquals(0, BigDecimal.valueOf(0.2).compareTo(em.find(ConversionFactor.class, factorId).getFactor()));
	}

	@Test
	void laRegionalCreaYSoloFactoresDeSusEmpresas() throws Exception {
		assertOk(guardar(regional, "/api/chain/map-layer", capa(null, "Capa nueva").replace("H34_CAPA", "H34_NUEVA")));
		assertOk(guardar(regional, "/api/chain/certification-type", sello(null, "Sello nuevo").replace("H34_SELLO", "H34_NUEVO")));
		assertOk(guardar(regional, "/api/chain/conversion/factors", factor(null, null)));
		assertOk(guardar(regional, "/api/chain/conversion/factors", factor(null, empresaPropiaId)));
		assertRechazado(guardar(regional, "/api/chain/conversion/factors", factor(null, empresaAjenaId)));
	}

	@Test
	void laAdministracionDelSistemaSigueEditando() throws Exception {
		assertOk(guardar(sistema, "/api/chain/map-layer", capa(capaId, "Capa editada")));
		assertOk(guardar(sistema, "/api/chain/certification-type", sello(selloId, "Sello editado")));
		assertOk(guardar(sistema, "/api/chain/conversion/factors", factor(factorId, empresaAjenaId)));
		em.flush();
		em.clear();
		assertEquals("Capa editada", em.find(MapLayer.class, capaId).getLabel());
	}

	// ---------------------------------------------------------------------- helpers

	private MvcResult guardar(Cookie sesion, String ruta, String cuerpo) throws Exception {
		return mockMvc.perform(put(ruta).cookie(sesion).contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andReturn();
	}

	private void assertRechazado(MvcResult r) throws Exception {
		String cuerpo = r.getResponse().getContentAsString();
		assertTrue(cuerpo.contains("\"status\":\"UNAUTHORIZED\""), "debería rechazarse: " + cuerpo);
	}

	private void assertOk(MvcResult r) throws Exception {
		assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
	}

	private String capa(Long id, String nombre) {
		return "{" + (id != null ? "\"id\":" + id + "," : "") + "\"code\":\"H34_CAPA\",\"label\":\"" + nombre
				+ "\",\"type\":\"XYZ\",\"url\":\"https://ejemplo.org/{z}/{x}/{y}.png\"}";
	}

	private String sello(Long id, String nombre) {
		return "{" + (id != null ? "\"id\":" + id + "," : "") + "\"code\":\"H34_SELLO\",\"label\":\"" + nombre + "\"}";
	}

	private String factor(Long id, Long empresa) {
		return "{" + (id != null ? "\"id\":" + id + "," : "") + "\"inputSemiProductId\":" + entradaId + ",\"outputSemiProductId\":" + salidaId
				+ ",\"factor\":0.25" + (empresa != null ? ",\"companyId\":" + empresa : "") + "}";
	}

	private User user(String email, UserRole role) {
		User user = new User();
		user.setEmail(email);
		user.setName(email);
		user.setSurname("Test");
		user.setPassword("not-used-in-this-test");
		user.setRole(role);
		user.setStatus(UserStatus.ACTIVE);
		em.persist(user);
		return user;
	}

	private Company company(String nombre) {
		Company company = new Company();
		company.setName(nombre);
		company.setStatus(CompanyStatus.ACTIVE);
		em.persist(company);
		return company;
	}

	private SemiProduct semiProduct(String nombre) {
		SemiProduct semiProduct = new SemiProduct();
		semiProduct.setName(nombre);
		semiProduct.setDescription(nombre);
		semiProduct.setSKU(false);
		semiProduct.setBuyable(true);
		semiProduct.setSKUEndCustomer(false);
		em.persist(semiProduct);
		return semiProduct;
	}
}
