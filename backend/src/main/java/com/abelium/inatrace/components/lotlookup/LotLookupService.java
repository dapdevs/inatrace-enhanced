package com.abelium.inatrace.components.lotlookup;

import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.common.BaseService;
import com.abelium.inatrace.components.gis.api.ApiGisStatus;
import com.abelium.inatrace.components.integrations.ApiExternalLot;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.LotLookup;
import com.abelium.inatrace.components.lotlookup.api.ApiLotCandidate;
import com.abelium.inatrace.db.entities.codebook.MeasureUnitType;
import com.abelium.inatrace.db.entities.common.UserCustomer;
import com.abelium.inatrace.db.entities.stockorder.ExternalLot;
import com.abelium.inatrace.db.entities.stockorder.StockOrder;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.security.utils.PermissionsUtil;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceException;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Lotes de café de la institución: cuáles se le pueden registrar a un productor, y el control
 * de que las entregas no tomen de un lote más café del que tiene. No escribe nada en el sistema
 * de la institución.
 */
@Lazy
@Service
public class LotLookupService extends BaseService {

	private static final String SIN_INTEGRACION = "none";

	/**
	 * Margen sobre el peso del lote. Al pasar de sacos a quintales la cantidad se redondea a dos
	 * decimales, y sin margen no se podría registrar el lote completo.
	 */
	private static final BigDecimal MARGEN = new BigDecimal("0.005");

	private final LotLookup lotLookup;

	public LotLookupService(LotLookup lotLookup) {
		this.lotLookup = lotLookup;
	}

	public ApiGisStatus getStatus() {
		String fuente = lotLookup.sourceName();
		return new ApiGisStatus(!SIN_INTEGRACION.equals(fuente), fuente);
	}

	/**
	 * Lotes disponibles de un productor ya registrado. Se pide el productor y no un código
	 * suelto: así solo se consultan los lotes de quien ya es de la empresa.
	 */
	public List<ApiLotCandidate> findAvailable(Long userCustomerId, CustomUserDetails user) throws ApiException {

		UserCustomer productor = em.find(UserCustomer.class, userCustomerId);
		if (productor == null || productor.getCompany() == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Invalid user customer ID");
		}
		PermissionsUtil.checkUserIfCompanyEnrolledOrSystemAdmin(productor.getCompany().getUsers().stream().toList(), user);

		String codigo = productor.getFarmerCompanyInternalId();
		if (codigo == null || codigo.isBlank()) {
			return List.of();
		}
		try {
			return lotLookup.findAvailableByProducer(codigo.trim()).stream()
					.filter(l -> !vencido(l) && l.totalKilos() != null)
					.map(this::aCandidato)
					.toList();
		} catch (ExternalSourceException e) {
			throw new ApiException(ApiStatus.UPSTREAM_HTTP_ERROR, e.getMessage());
		}
	}

	/**
	 * Relaciona una entrega con el lote del que sale el café. Se llama al guardarla, con el
	 * productor, la cantidad y la unidad ya asignados, dentro de su misma transacción.
	 *
	 * @param lotCode código del lote; nulo deja el que tenía (una interfaz que no conoce el campo
	 *                no lo borra) y vacío lo quita
	 */
	public void assignToDelivery(StockOrder entrega, String lotCode) throws ApiException {

		if (lotCode != null && lotCode.isBlank()) {
			entrega.setExternalLot(null);
			return;
		}
		ExternalLot actual = entrega.getExternalLot();
		if (lotCode == null && actual == null) {
			return;
		}

		ExternalLot lote = lotCode == null || (actual != null && actual.getCode().equals(lotCode.trim()))
				? em.find(ExternalLot.class, actual.getId(), LockModeType.PESSIMISTIC_WRITE)
				: registrar(lotCode.trim());

		UserCustomer productor = entrega.getProducerUserCustomer();
		String codigo = productor == null ? null : productor.getFarmerCompanyInternalId();
		if (codigo == null || !lote.getProducerCodes().contains(codigo.trim())) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "The lot does not belong to the producer of this order");
		}

		BigDecimal kilos = kilos(entrega);
		if (kilos == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "The measure unit has no weight, so the lot quantity cannot be checked");
		}
		BigDecimal tope = lote.getTotalKilos().multiply(BigDecimal.ONE.add(MARGEN));
		if (usados(lote, entrega.getId(), LockModeType.PESSIMISTIC_READ).add(kilos).compareTo(tope) > 0) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "The delivery exceeds what is left of the lot");
		}
		entrega.setExternalLot(lote);
	}

	/** Consulta el lote, comprueba que se pueda usar y devuelve su fila bloqueada. */
	private ExternalLot registrar(String codigo) throws ApiException {

		ApiExternalLot externo;
		try {
			externo = lotLookup.findByCode(codigo)
					.orElseThrow(() -> new ApiException(ApiStatus.INVALID_REQUEST, "No lot with that code"));
		} catch (ExternalSourceException e) {
			throw new ApiException(ApiStatus.UPSTREAM_HTTP_ERROR, e.getMessage());
		}
		if (!externo.isAvailable() || vencido(externo) || externo.totalKilos() == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "The lot is not available");
		}

		ExternalLot lote = buscar(externo.getCode(), LockModeType.PESSIMISTIC_WRITE).orElseGet(ExternalLot::new);
		lote.setSource(lotLookup.sourceName());
		lote.setCode(externo.getCode());
		lote.setTotalKilos(externo.totalKilos());
		lote.setProducerCodes(externo.getProducerCodes());

		if (lote.getId() == null) {
			try {
				em.persist(lote);
				em.flush();
			} catch (PersistenceException e) {
				// Alguien registró el mismo lote en este instante: al reintentar ya se ve su entrega.
				throw new ApiException(ApiStatus.CONFLICT, "The lot is being used by another delivery");
			}
		}
		return lote;
	}

	private Optional<ExternalLot> buscar(String codigo, LockModeType bloqueo) {
		return em.createQuery("SELECT l FROM ExternalLot l WHERE l.source = :source AND l.code = :code", ExternalLot.class)
				.setParameter("source", lotLookup.sourceName())
				.setParameter("code", codigo)
				.setLockMode(bloqueo)
				.getResultList().stream().findFirst();
	}

	/**
	 * Kilos del lote tomados por otras entregas, de cualquier empresa.
	 *
	 * <p>Al guardar se lee con bloqueo: en MySQL una lectura común usa la foto del inicio de la
	 * transacción y no vería la entrega que otra persona confirmó mientras se esperaba el lote.</p>
	 */
	private BigDecimal usados(ExternalLot lote, Long salvoEntrega, LockModeType bloqueo) {
		return em.createQuery("SELECT so FROM StockOrder so WHERE so.externalLot = :lote", StockOrder.class)
				.setParameter("lote", lote)
				.setLockMode(bloqueo)
				.getResultList().stream()
				.filter(so -> !so.getId().equals(salvoEntrega))
				.map(LotLookupService::kilos)
				.filter(Objects::nonNull)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private static BigDecimal kilos(StockOrder entrega) {
		MeasureUnitType unidad = entrega.getMeasurementUnitType();
		if (entrega.getTotalQuantity() == null || unidad == null || unidad.getWeight() == null || unidad.getWeight().signum() <= 0) {
			return null;
		}
		return entrega.getTotalQuantity().multiply(unidad.getWeight());
	}

	private static boolean vencido(ApiExternalLot lote) {
		return lote.getExpiresOn() != null && lote.getExpiresOn().isBefore(LocalDate.now());
	}

	private ApiLotCandidate aCandidato(ApiExternalLot lote) {

		BigDecimal quedan = buscar(lote.getCode(), LockModeType.NONE)
				.map(l -> lote.totalKilos().subtract(usados(l, null, LockModeType.NONE)))
				.orElseGet(lote::totalKilos);

		ApiLotCandidate c = new ApiLotCandidate();
		c.setCode(lote.getCode());
		c.setCoffeeState(lote.getCoffeeState());
		c.setSpecies(lote.getSpecies());
		c.setQuantity(lote.getQuantity());
		c.setUnit(lote.getUnit());
		c.setKilosPerUnit(lote.getKilosPerUnit());
		c.setProductionDate(lote.getProductionDate());
		c.setExpiresOn(lote.getExpiresOn());
		// Lo que cabe en el margen es redondeo, no café que quede.
		BigDecimal redondeo = lote.totalKilos().multiply(MARGEN);
		c.setRemainingKilos((quedan.compareTo(redondeo) <= 0 ? BigDecimal.ZERO : quedan).setScale(2, RoundingMode.HALF_UP));
		return c;
	}
}
