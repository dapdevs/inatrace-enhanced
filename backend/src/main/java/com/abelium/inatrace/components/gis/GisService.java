package com.abelium.inatrace.components.gis;

import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.company.api.ApiPlot;
import com.abelium.inatrace.components.company.api.ApiPlotCoordinate;
import com.abelium.inatrace.components.gis.api.ApiGisStatus;
import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.PlotGeometryProvider;
import com.abelium.inatrace.db.entities.company.Company;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.security.utils.PermissionsUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Traduce las parcelas del sistema geoespacial externo al modelo de parcela de INATrace.
 *
 * <p>Es el único punto donde ocurre esa conversión. El servicio depende del <b>puerto</b>
 * {@link PlotGeometryProvider}, así que no sabe —ni le importa— si detrás hay un ArcGIS,
 * otro proveedor, o nada.
 */
@Lazy
@Service
public class GisService {

	private static final String SIN_INTEGRACION = "none";

	private final PlotGeometryProvider plotGeometryProvider;

	@PersistenceContext
	private EntityManager em;

	public GisService(PlotGeometryProvider plotGeometryProvider) {
		this.plotGeometryProvider = plotGeometryProvider;
	}

	public ApiGisStatus getStatus() {
		String fuente = plotGeometryProvider.sourceName();
		return new ApiGisStatus(!SIN_INTEGRACION.equals(fuente), fuente);
	}

	/**
	 * Parcelas del sistema externo asociadas a un productor, ya con la forma de una parcela
	 * de INATrace, listas para revisarse y guardarse por el camino habitual.
	 *
	 * <p>No se persiste nada acá: quien decide qué parcelas incorporar es la persona que
	 * está editando el productor.</p>
	 */
	public List<ApiPlot> findPlotsByProducer(String producerCode, Long companyId, CustomUserDetails user) throws ApiException {

		autorizar(producerCode, companyId, user);
		try {
			return findPlotsByProducer(producerCode);
		} catch (ExternalSourceException e) {
			throw new ApiException(ApiStatus.UPSTREAM_HTTP_ERROR, e.getMessage());
		}
	}

	/**
	 * El GIS es de la institución y responde por cualquier código de productor, así que el
	 * control va acá: quien consulta tiene que pertenecer a la empresa desde la que importa,
	 * y si el código ya es de un productor registrado, ese productor tiene que ser de esa
	 * empresa. Un código sin productor registrado se puede consultar: es el caso del alta de
	 * un productor nuevo.
	 */
	public void autorizar(String producerCode, Long companyId, CustomUserDetails user) throws ApiException {

		if (companyId == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Company ID is required");
		}
		Company company = em.find(Company.class, companyId);
		if (company == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Invalid company ID");
		}
		PermissionsUtil.checkUserIfCompanyEnrolledOrSystemAdmin(company.getUsers().stream().toList(), user);

		List<Long> empresas = em.createQuery(
						"SELECT DISTINCT uc.company.id FROM UserCustomer uc WHERE uc.farmerCompanyInternalId = :code", Long.class)
				.setParameter("code", producerCode)
				.getResultList();
		if (!empresas.isEmpty() && !empresas.contains(companyId)) {
			throw new ApiException(ApiStatus.UNAUTHORIZED, "Producer belongs to another company");
		}
	}

	List<ApiPlot> findPlotsByProducer(String producerCode) {

		return plotGeometryProvider.findPlotsByProducer(producerCode).stream()
				.map(GisService::toApiPlot)
				.collect(Collectors.toList());
	}

	public static ApiPlot toApiPlot(ApiExternalPlot externalPlot) {

		ApiPlot apiPlot = new ApiPlot();

		// Sin id: es una parcela candidata, todavía no existe en INATrace.
		apiPlot.setExternalId(externalPlot.getExternalId());
		apiPlot.setPlotName(nombreDe(externalPlot));

		if (externalPlot.getSizeHa() != null) {
			apiPlot.setSize(externalPlot.getSizeHa());
			apiPlot.setUnit("ha");
		}
		apiPlot.setNumberOfPlants(externalPlot.getNumberOfPlants());
		if (externalPlot.getOrganicSince() != null) {
			apiPlot.setOrganicStartOfTransition(java.sql.Date.valueOf(externalPlot.getOrganicSince()));
		}

		List<ApiPlotCoordinate> coordenadas = new ArrayList<>();

		if (externalPlot.getCoordinates() != null) {
			externalPlot.getCoordinates().forEach(coordenadaExterna -> {
				ApiPlotCoordinate coordenada = new ApiPlotCoordinate();
				coordenada.setLatitude(coordenadaExterna.getLatitude());
				coordenada.setLongitude(coordenadaExterna.getLongitude());
				coordenadas.add(coordenada);
			});
		}

		apiPlot.setCoordinates(coordenadas);

		return apiPlot;
	}

	/**
	 * Si el servicio externo no trae un nombre legible, se usa su identificador: es
	 * preferible a dejar la parcela sin nombre en la lista.
	 */
	private static String nombreDe(ApiExternalPlot externalPlot) {

		if (externalPlot.getName() != null && !externalPlot.getName().isBlank()) {
			return externalPlot.getName();
		}

		return externalPlot.getExternalId() != null
				? "GIS " + externalPlot.getExternalId()
				: null;
	}
}
