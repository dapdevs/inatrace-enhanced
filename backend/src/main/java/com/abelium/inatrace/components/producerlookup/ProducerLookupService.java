package com.abelium.inatrace.components.producerlookup;

import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.gis.GisService;
import com.abelium.inatrace.components.gis.api.ApiGisStatus;
import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ApiExternalProducer;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.PlotGeometryProvider;
import com.abelium.inatrace.components.integrations.ProducerLookup;
import com.abelium.inatrace.components.producerlookup.api.ApiProducerCandidate;
import com.abelium.inatrace.security.service.CustomUserDetails;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Busca un productor en el sistema de la institución para incorporarlo a una empresa sin
 * volver a escribir sus datos. Solo lee, y no guarda nada en INATrace.
 *
 * <p>Las parcelas salen del GIS de la institución, si está conectado, con el mismo código.
 */
@Lazy
@Service
public class ProducerLookupService {

	private static final Logger logger = LoggerFactory.getLogger(ProducerLookupService.class);
	private static final String SIN_INTEGRACION = "none";
	private static final int LARGO_MAXIMO = 64;

	private final ProducerLookup producerLookup;
	private final PlotGeometryProvider plotGeometryProvider;
	private final GisService gisService;

	@PersistenceContext
	private EntityManager em;

	public ProducerLookupService(ProducerLookup producerLookup, PlotGeometryProvider plotGeometryProvider, GisService gisService) {
		this.producerLookup = producerLookup;
		this.plotGeometryProvider = plotGeometryProvider;
		this.gisService = gisService;
	}

	public ApiGisStatus getStatus() {
		String fuente = producerLookup.sourceName();
		return new ApiGisStatus(!SIN_INTEGRACION.equals(fuente), fuente);
	}

	public ApiProducerCandidate find(String affiliateCode, Long companyId, CustomUserDetails user) throws ApiException {

		String codigo = affiliateCode == null ? "" : affiliateCode.trim();
		if (codigo.isEmpty() || codigo.length() > LARGO_MAXIMO || codigo.matches("\\.+")) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Invalid producer code");
		}
		// Las mismas reglas que el GIS: son datos personales de quien todavía no es de la empresa.
		gisService.autorizar(codigo, companyId, user);

		ApiExternalProducer externo;
		try {
			externo = producerLookup.findByAffiliateCode(codigo)
					.orElseThrow(() -> new ApiException(ApiStatus.NOT_FOUND, "No producer with that code"));
		} catch (ExternalSourceException e) {
			throw new ApiException(ApiStatus.UPSTREAM_HTTP_ERROR, e.getMessage());
		}

		ApiProducerCandidate candidato = new ApiProducerCandidate();
		candidato.setAffiliateCode(externo.getAffiliateCode());
		candidato.setName(externo.getName());
		candidato.setSurname(externo.getSurname());
		candidato.setGender(externo.getGender());
		candidato.setCountryCode(externo.getCountryCode());
		candidato.setState(externo.getState());
		candidato.setCity(externo.getCity());
		candidato.setAddress(externo.getAddress());
		candidato.setPhone(externo.getPhone());
		candidato.setEmail(externo.getEmail());
		candidato.setActive(externo.getActive());
		candidato.setProductionUnitName(externo.getProductionUnitName());
		candidato.setCertifications(externo.getCertifications());
		traerParcelas(externo, candidato);
		candidato.setUserCustomerId(yaRegistrado(externo.getAffiliateCode(), companyId));
		return candidato;
	}

	private void traerParcelas(ApiExternalProducer externo, ApiProducerCandidate candidato) {
		try {
			List<ApiExternalPlot> parcelas = plotGeometryProvider.findPlotsByProducer(externo.getAffiliateCode());
			parcelas.stream()
					// Sin nombre en el GIS, el de la finca dice más que un código.
					.filter(p -> p.getName() == null && externo.getProductionUnitName() != null)
					.forEach(p -> p.setName(externo.getProductionUnitName()));
			candidato.setPlots(parcelas.stream().map(GisService::toApiPlot).toList());
		} catch (ExternalSourceException e) {
			// El productor sirve igual: las parcelas se pueden traer del GIS o dibujar después.
			logger.warn("Productor {} sin parcelas: {}", externo.getAffiliateCode(), e.getMessage());
			candidato.setPlotsUnavailable(true);
		}
	}

	private Long yaRegistrado(String codigo, Long companyId) {
		List<Long> ids = em.createQuery(
						"SELECT uc.id FROM UserCustomer uc WHERE uc.farmerCompanyInternalId = :code AND uc.company.id = :companyId ORDER BY uc.id", Long.class)
				.setParameter("code", codigo)
				.setParameter("companyId", companyId)
				.setMaxResults(1)
				.getResultList();
		return ids.isEmpty() ? null : ids.get(0);
	}
}
