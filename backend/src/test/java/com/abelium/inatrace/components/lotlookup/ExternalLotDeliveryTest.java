package com.abelium.inatrace.components.lotlookup;

import com.abelium.inatrace.components.common.TokenService;
import com.abelium.inatrace.components.integrations.ApiExternalLot;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.LotLookup;
import com.abelium.inatrace.db.entities.codebook.FacilityType;
import com.abelium.inatrace.db.entities.codebook.MeasureUnitType;
import com.abelium.inatrace.db.entities.codebook.SemiProduct;
import com.abelium.inatrace.db.entities.common.Address;
import com.abelium.inatrace.db.entities.common.User;
import com.abelium.inatrace.db.entities.common.UserCustomer;
import com.abelium.inatrace.db.entities.company.Company;
import com.abelium.inatrace.db.entities.company.CompanyUser;
import com.abelium.inatrace.db.entities.facility.Facility;
import com.abelium.inatrace.db.entities.facility.FacilityLocation;
import com.abelium.inatrace.support.AbstractDatabaseIntegrationTest;
import com.abelium.inatrace.types.CompanyStatus;
import com.abelium.inatrace.types.CompanyUserRole;
import com.abelium.inatrace.types.UserCustomerType;
import com.abelium.inatrace.types.UserRole;
import com.abelium.inatrace.types.UserStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Entregas que toman café de un lote de la institución, por HTTP y contra una base real: que solo
 * se use el lote de ese productor, y que entre todas no pasen de lo que el lote tiene, tampoco
 * cuando dos personas guardan a la vez.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureTestRestTemplate
@Timeout(value = 90, unit = TimeUnit.SECONDS)
class ExternalLotDeliveryTest extends AbstractDatabaseIntegrationTest {

	@Autowired private TestRestTemplate rest;
	@Autowired private PlatformTransactionManager txManager;
	@Autowired private TokenService tokenService;
	@PersistenceContext private EntityManager em;
	@MockitoBean private LotLookup lotLookup;

	@Value("${INATrace.auth.accessTokenCookieName}")
	private String accessCookieName;

	private final ObjectMapper mapper = new ObjectMapper();
	private final String sufijo = UUID.randomUUID().toString().substring(0, 8);
	private final String unidad = "UP-" + sufijo;
	private final String codigo = "LT-" + sufijo;

	private Long empresa;
	private Long instalacion;
	private Long productor;
	private Long otroProductor;
	private Long enKilos;
	private Long enQuintales;
	private Long sinPeso;
	private String sesion;
	private String sesionAjena;
	private final List<Long> creados = new ArrayList<>();

	@BeforeEach
	void sembrar() {
		rest.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
		when(lotLookup.sourceName()).thenReturn("coffee-search");
		tx().executeWithoutResult(s -> {
			Company propia = empresa("Lotes " + sufijo);
			Company ajena = empresa("Ajena " + sufijo);
			sesion = sesion(propia, "lotes");
			sesionAjena = sesion(ajena, "ajena");
			FacilityType tipo = new FacilityType("LOTES_" + sufijo, "Acopio");
			em.persist(tipo);
			FacilityLocation lugar = new FacilityLocation();
			// Con todos los campos vacíos, Hibernate la devuelve nula.
			Address direccion = new Address();
			direccion.setCity("La Libertad");
			lugar.setAddress(direccion);
			em.persist(lugar);
			Facility f = new Facility();
			f.setName("Acopio " + sufijo);
			f.setCompany(propia);
			f.setFacilityLocation(lugar);
			f.setFacilityType(tipo);
			f.setIsCollectionFacility(true);
			f.setIsDeactivated(false);
			em.persist(f);
			productor = productor(propia, unidad);
			otroProductor = productor(propia, "UP-otra-" + sufijo);
			enKilos = producto("KG_", BigDecimal.ONE);
			enQuintales = producto("QQ_", new BigDecimal("46"));
			sinPeso = producto("SP_", null);
			em.flush();
			empresa = propia.getId();
			instalacion = f.getId();
		});
		ofrecer(lote());
	}

	/** Las entregas se borran: la base es compartida con otras pruebas. */
	@AfterEach
	void limpiar() {
		tx().executeWithoutResult(s -> {
			creados.forEach(id -> Optional.ofNullable(em.find(com.abelium.inatrace.db.entities.stockorder.StockOrder.class, id)).ifPresent(em::remove));
			em.flush();
			em.createQuery("DELETE FROM ExternalLot l WHERE l.code = :c").setParameter("c", codigo).executeUpdate();
		});
	}

	@Test
	@DisplayName("Una entrega toma parte del lote, y la lista muestra lo que queda")
	void descuentaLoUsado() throws Exception {

		assertThat(quedan()).isEqualByComparingTo("1725");
		Long id = ok(guardar(null, enQuintales, productor, "10", codigo));

		ResponseEntity<String> ficha = pedir(HttpMethod.GET, "/api/chain/stock-order/" + id, null, sesion);
		assertThat(datos(ficha).path("externalLotCode").asText()).as(ficha.getBody()).isEqualTo(codigo);
		// 10 quintales de 46 kg.
		assertThat(quedan()).isEqualByComparingTo("1265");
	}

	@Test
	@DisplayName("No se puede tomar más de lo que queda; editar la misma entrega no la cuenta dos veces")
	void noSePasaDelLote() throws Exception {

		Long id = ok(guardar(null, enKilos, productor, "1000", codigo));
		rechaza(guardar(null, enKilos, productor, "800", codigo), "exceeds what is left");
		ok(guardar(id, enKilos, productor, "1700", codigo));
		rechaza(guardar(id, enKilos, productor, "1800", codigo), "exceeds what is left");
		// Lo que falta por redondeo no se ofrece como café.
		ok(guardar(id, enKilos, productor, "1724.5", codigo));
		assertThat(quedan()).isEqualByComparingTo("0");
	}

	@Test
	@DisplayName("Una interfaz que no conoce el campo no borra el lote; un texto vacío sí lo quita y libera el café")
	void conservarYQuitar() throws Exception {

		Long id = ok(guardar(null, enKilos, productor, "1000", codigo));
		ok(guardar(id, enKilos, productor, "900", null));
		assertThat(quedan()).isEqualByComparingTo("825");
		// Sin mencionar el lote, el tope sigue valiendo.
		rechaza(guardar(id, enKilos, productor, "2000", null), "exceeds what is left");
		ok(guardar(id, enKilos, productor, "2000", ""));
		assertThat(quedan()).isEqualByComparingTo("1725");
	}

	@Test
	@DisplayName("Solo se acepta un lote disponible y de ese productor, en una unidad con peso")
	void loteValido() throws Exception {

		rechaza(guardar(null, enKilos, otroProductor, "10", codigo), "does not belong to the producer");
		rechaza(guardar(null, sinPeso, productor, "10", codigo), "no weight");
		rechaza(guardar(null, enKilos, productor, "10", "LT-NO-EXISTE"), "No lot with that code");

		ApiExternalLot vencido = lote();
		vencido.setExpiresOn(LocalDate.now().minusDays(1));
		ofrecer(vencido);
		rechaza(guardar(null, enKilos, productor, "10", codigo), "not available");
		assertThat(datos(listar(sesion))).isEmpty();

		ApiExternalLot vendido = lote();
		vendido.setAvailable(false);
		ofrecer(vendido);
		rechaza(guardar(null, enKilos, productor, "10", codigo), "not available");
	}

	@Test
	@DisplayName("Con el servicio caído no se registra un lote nuevo, pero sí se edita una entrega que ya lo tiene")
	void servicioCaido() throws Exception {

		Long id = ok(guardar(null, enKilos, productor, "100", codigo));
		when(lotLookup.findByCode("LT-OTRO")).thenThrow(new ExternalSourceException("coffee-search", "caído", null));
		when(lotLookup.findByCode(codigo)).thenThrow(new ExternalSourceException("coffee-search", "caído", null));
		when(lotLookup.findAvailableByProducer(unidad)).thenThrow(new ExternalSourceException("coffee-search", "caído", null));

		assertThat(guardar(null, enKilos, productor, "10", "LT-OTRO").getBody()).contains("UPSTREAM_HTTP_ERROR");
		assertThat(listar(sesion).getBody()).contains("UPSTREAM_HTTP_ERROR");
		ok(guardar(id, enKilos, productor, "120", codigo));
	}

	@Test
	@DisplayName("Otra empresa no puede ver los lotes de un productor que no es suyo")
	void otraEmpresa() {
		ResponseEntity<String> r = listar(sesionAjena);
		assertThat(r.getStatusCode().is4xxClientError()).isTrue();
		assertThat(r.getBody()).doesNotContain(codigo);
	}

	@Test
	@DisplayName("Dos entregas a la vez no toman el mismo café, sea la primera vez del lote o no")
	void aLaVez() throws Exception {

		// Primera vez: todavía no existe la fila que se bloquea.
		assertThat(guardarALaVez(4, "1000")).isEqualTo(1);
		assertThat(quedan()).isEqualByComparingTo("725");
		// Con la fila creada: cada una espera a la anterior y ve lo que tomó.
		assertThat(guardarALaVez(4, "500")).isEqualTo(1);
		assertThat(quedan()).isEqualByComparingTo("225");
	}

	private long guardarALaVez(int cuantas, String kilos) throws Exception {

		ExecutorService hilos = Executors.newFixedThreadPool(cuantas);
		CountDownLatch salida = new CountDownLatch(1);
		try {
			List<Future<ResponseEntity<String>>> pedidos = new ArrayList<>();
			for (int i = 0; i < cuantas; i++) {
				pedidos.add(hilos.submit(() -> {
					salida.await();
					return guardar(null, enKilos, productor, kilos, codigo);
				}));
			}
			salida.countDown();
			long guardadas = 0;
			for (Future<ResponseEntity<String>> p : pedidos) {
				ResponseEntity<String> r = p.get(45, TimeUnit.SECONDS);
				if (r.getStatusCode().is2xxSuccessful()) {
					guardadas++;
					creados.add(datos(r).path("id").asLong());
				}
			}
			return guardadas;
		} finally {
			hilos.shutdownNow();
		}
	}

	// ---------- Ayudas ----------

	private ApiExternalLot lote() {
		ApiExternalLot l = new ApiExternalLot();
		l.setCode(codigo);
		l.setProducerCodes(List.of(unidad));
		l.setCoffeeState(ApiExternalLot.CoffeeState.PARCHMENT);
		l.setQuantity(new BigDecimal("25"));
		l.setUnit("saco");
		l.setKilosPerUnit(new BigDecimal("69"));
		l.setProductionDate(LocalDate.of(2026, 11, 20));
		l.setExpiresOn(LocalDate.now());
		l.setAvailable(true);
		return l;
	}

	private void ofrecer(ApiExternalLot l) {
		when(lotLookup.findByCode(codigo)).thenReturn(Optional.of(l));
		when(lotLookup.findAvailableByProducer(unidad)).thenReturn(l.isAvailable() ? List.of(l) : List.of());
	}

	private BigDecimal quedan() throws Exception {
		return datos(listar(sesion)).path(0).path("remainingKilos").decimalValue();
	}

	private ResponseEntity<String> listar(String conSesion) {
		return pedir(HttpMethod.GET, "/api/chain/lot-lookup?userCustomerId=" + productor, null, conSesion);
	}

	private ResponseEntity<String> guardar(Long id, Long semi, Long de, String cantidad, String lote) {
		String cuerpo = """
				{%s"identifier":"LOTE-%s","orderType":"PURCHASE_ORDER","facility":{"id":%d},"semiProduct":{"id":%d},
				 "producerUserCustomer":{"id":%d},"totalQuantity":%s,"totalGrossQuantity":%s,"fulfilledQuantity":%s,"availableQuantity":%s,
				 "priceDeterminedLater":true,"preferredWayOfPayment":"BANK_TRANSFER","productionDate":"2026-12-01","currency":"GTQ"%s}
				""".formatted(id == null ? "" : "\"id\":" + id + ",", UUID.randomUUID(), instalacion, semi, de, cantidad, cantidad, cantidad, cantidad,
				lote == null ? "" : ",\"externalLotCode\":\"" + lote + "\"");
		return pedir(HttpMethod.PUT, "/api/chain/stock-order", cuerpo, sesion);
	}

	private ResponseEntity<String> pedir(HttpMethod metodo, String ruta, String cuerpo, String conSesion) {
		HttpHeaders h = new HttpHeaders();
		h.setContentType(MediaType.APPLICATION_JSON);
		h.add(HttpHeaders.COOKIE, conSesion);
		return rest.exchange(ruta, metodo, new HttpEntity<>(cuerpo, h), String.class);
	}

	private Long ok(ResponseEntity<String> r) throws Exception {
		assertThat(r.getStatusCode().is2xxSuccessful()).as(r.getBody()).isTrue();
		Long id = datos(r).path("id").asLong();
		creados.add(id);
		return id;
	}

	private static void rechaza(ResponseEntity<String> r, String motivo) {
		assertThat(r.getStatusCode().is4xxClientError()).as(r.getBody()).isTrue();
		assertThat(r.getBody()).contains(motivo);
	}

	private JsonNode datos(ResponseEntity<String> r) throws Exception {
		return mapper.readTree(r.getBody()).path("data");
	}

	private TransactionTemplate tx() {
		return new TransactionTemplate(txManager);
	}

	private Company empresa(String nombre) {
		Company c = new Company();
		c.setName(nombre);
		c.setStatus(CompanyStatus.ACTIVE);
		em.persist(c);
		return c;
	}

	private String sesion(Company c, String quien) {
		User u = new User();
		u.setEmail(quien + "-" + sufijo + "@test.invalid");
		u.setName("Ana");
		u.setSurname("Prueba");
		u.setPassword("not-used");
		u.setRole(UserRole.USER);
		u.setStatus(UserStatus.ACTIVE);
		em.persist(u);
		CompanyUser cu = new CompanyUser();
		cu.setCompany(c);
		cu.setUser(u);
		cu.setRole(CompanyUserRole.COMPANY_ADMIN);
		em.persist(cu);
		c.getUsers().add(cu);
		em.flush();
		return accessCookieName + "=" + tokenService.createAccessToken(u);
	}

	private Long productor(Company c, String codigoInterno) {
		UserCustomer p = new UserCustomer();
		p.setName("Productor");
		p.setSurname(sufijo);
		p.setType(UserCustomerType.FARMER);
		p.setCompany(c);
		p.setFarmerCompanyInternalId(codigoInterno);
		em.persist(p);
		return p.getId();
	}

	private Long producto(String prefijo, BigDecimal peso) {
		MeasureUnitType u = new MeasureUnitType(prefijo + sufijo, prefijo, peso);
		em.persist(u);
		SemiProduct s = new SemiProduct();
		s.setName(prefijo + sufijo);
		s.setBuyable(true);
		s.setMeasurementUnitType(u);
		em.persist(s);
		return s.getId();
	}
}
