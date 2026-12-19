package com.abelium.inatrace.components.conversion;

import com.abelium.inatrace.api.ApiBaseEntity;
import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.common.BaseService;
import com.abelium.inatrace.tools.Queries;
import com.abelium.inatrace.components.conversion.api.ApiConversionEstimate;
import com.abelium.inatrace.components.conversion.api.ApiConversionFactor;
import com.abelium.inatrace.db.entities.codebook.ConversionFactor;
import com.abelium.inatrace.db.entities.codebook.SemiProduct;
import com.abelium.inatrace.db.entities.company.Company;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.security.utils.PermissionsUtil;
import com.abelium.inatrace.types.UserRole;
import jakarta.transaction.Transactional;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Conversiones y rendimientos entre productos intermedios de la cadena.
 *
 * <p>Los factores son datos que carga la institución, no reglas escritas en el código. Este
 * servicio decide cuál aplica y hace la cuenta.</p>
 */
@Lazy
@Service
public class ConversionService extends BaseService {

	/** Decimales de los resultados. Suficiente para pesos y porcentajes de rendimiento. */
	private static final int ESCALA = 4;

	/**
	 * Factores visibles para quien consulta: los de una empresa (más los generales) solo si
	 * pertenece a ella; sin empresa, todos para la administración del sistema y solo los
	 * generales para el resto. Los de una empresa son datos de esa empresa.
	 */
	public List<ApiConversionFactor> getConversionFactors(Long companyId, CustomUserDetails user) throws ApiException {

		if (companyId != null) {
			autorizarEmpresa(companyId, user);
			return getConversionFactors(companyId);
		}
		if (esAdministracion(user)) {
			return getConversionFactors(null);
		}
		return em.createQuery("SELECT cf FROM ConversionFactor cf WHERE cf.company IS NULL ORDER BY cf.id", ConversionFactor.class)
				.getResultList().stream()
				.map(ConversionService::toApi)
				.collect(Collectors.toList());
	}

	/** El cálculo con el factor de una empresa también exige pertenecer a ella. */
	public ApiConversionEstimate estimate(Long inputSemiProductId, Long outputSemiProductId, BigDecimal inputQuantity,
	                                      BigDecimal actualOutputQuantity, Long companyId, CustomUserDetails user) throws ApiException {

		if (companyId != null) {
			autorizarEmpresa(companyId, user);
		}
		return estimate(inputSemiProductId, outputSemiProductId, inputQuantity, actualOutputQuantity, companyId);
	}

	private void autorizarEmpresa(Long companyId, CustomUserDetails user) throws ApiException {

		Company company = em.find(Company.class, companyId);
		if (company == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Invalid company ID");
		}
		PermissionsUtil.checkUserIfCompanyEnrolledOrSystemAdmin(company.getUsers().stream().toList(), user);
	}

	private static boolean esAdministracion(CustomUserDetails user) {
		return user != null && (user.getUserRole() == UserRole.SYSTEM_ADMIN || user.getUserRole() == UserRole.REGIONAL_ADMIN);
	}

	List<ApiConversionFactor> getConversionFactors(Long companyId) {

		String consulta = companyId == null
				? "SELECT cf FROM ConversionFactor cf ORDER BY cf.id"
				: "SELECT cf FROM ConversionFactor cf WHERE cf.company IS NULL OR cf.company.id = :companyId ORDER BY cf.id";

		var query = em.createQuery(consulta, ConversionFactor.class);

		if (companyId != null) {
			query.setParameter("companyId", companyId);
		}

		return query.getResultList().stream()
				.map(ConversionService::toApi)
				.collect(Collectors.toList());
	}

	/**
	 * Calcula cuánto debería salir, y si se informa lo que salió de verdad, el rendimiento
	 * obtenido y cuánto se aparta de lo esperado.
	 *
	 * <p>El factor es por peso. Cada cantidad viene en la unidad de medida de su producto, así que
	 * si esas unidades pesan distinto (entra en quintales, sale en sacos) se convierte con su peso.</p>
	 *
	 * @param actualOutputQuantity cantidad real de salida, o nulo si todavía no se conoce
	 */
	public ApiConversionEstimate estimate(Long inputSemiProductId,
	                                      Long outputSemiProductId,
	                                      BigDecimal inputQuantity,
	                                      BigDecimal actualOutputQuantity,
	                                      Long companyId) throws ApiException {

		if (inputQuantity == null || inputQuantity.signum() <= 0) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Input quantity must be greater than zero");
		}

		ConversionFactor factor = buscarFactor(inputSemiProductId, outputSemiProductId, companyId)
				.orElseThrow(() -> new ApiException(ApiStatus.INVALID_REQUEST,
						"No conversion factor configured between those semi-products"));

		ApiConversionEstimate estimacion = new ApiConversionEstimate();
		estimacion.setInputQuantity(inputQuantity);
		estimacion.setFactor(factor.getFactor());
		estimacion.setCompanySpecific(factor.getCompany() != null);

		BigDecimal pesoEntrada = peso(factor.getInputSemiProduct());
		BigDecimal pesoSalida = peso(factor.getOutputSemiProduct());

		// Si falta el peso de alguna unidad no hay con qué convertir: se toman como la misma.
		if (pesoEntrada == null || pesoSalida == null) {
			pesoEntrada = BigDecimal.ONE;
			pesoSalida = BigDecimal.ONE;
		}

		estimacion.setExpectedOutputQuantity(
				inputQuantity.multiply(factor.getFactor()).multiply(pesoEntrada)
						.divide(pesoSalida, ESCALA, RoundingMode.HALF_UP));

		if (actualOutputQuantity != null) {

			estimacion.setActualOutputQuantity(actualOutputQuantity);
			estimacion.setActualYield(
					actualOutputQuantity.multiply(pesoSalida)
							.divide(inputQuantity.multiply(pesoEntrada), ESCALA, RoundingMode.HALF_UP));

			BigDecimal esperado = estimacion.getExpectedOutputQuantity();

			// Un factor de cero haría estallar la división. No debería existir —se valida al
			// guardar— pero un dato viejo o cargado por otra vía podría traerlo.
			if (esperado.signum() > 0) {
				estimacion.setPerformance(
						actualOutputQuantity.divide(esperado, ESCALA, RoundingMode.HALF_UP));
			}
		}

		return estimacion;
	}

	/** Peso en kilos de la unidad en que se mide un producto, o nulo si no está definido. */
	private static BigDecimal peso(SemiProduct producto) {

		if (producto == null || producto.getMeasurementUnitType() == null) {
			return null;
		}
		BigDecimal peso = producto.getMeasurementUnitType().getWeight();
		return peso != null && peso.signum() > 0 ? peso : null;
	}

	/**
	 * El factor de la institución gana sobre el compartido: una cooperativa que midió sus
	 * propios rendimientos debe ver los suyos, no un promedio ajeno.
	 */
	private Optional<ConversionFactor> buscarFactor(Long inputSemiProductId, Long outputSemiProductId, Long companyId) {

		List<ConversionFactor> candidatos = em.createQuery(
						"SELECT cf FROM ConversionFactor cf "
								+ "WHERE cf.inputSemiProduct.id = :input "
								+ "AND cf.outputSemiProduct.id = :output "
								+ "AND (cf.enabled IS NULL OR cf.enabled = TRUE) "
								+ "AND (cf.company IS NULL OR cf.company.id = :companyId)",
						ConversionFactor.class)
				.setParameter("input", inputSemiProductId)
				.setParameter("output", outputSemiProductId)
				.setParameter("companyId", companyId)
				.getResultList();

		return candidatos.stream()
				.filter(cf -> cf.getCompany() != null)
				.findFirst()
				.or(() -> candidatos.stream().findFirst());
	}

	@Transactional
	public ApiBaseEntity createOrUpdate(CustomUserDetails authUser, ApiConversionFactor api) throws ApiException {

		validar(api);

		if (authUser.getUserRole() == UserRole.REGIONAL_ADMIN) {
			// Editing is not permitted for Regional admin (as in the other codebooks), and a factor of a
			// company can only be created for a company the Regional admin is enrolled in.
			if (api.getId() != null) {
				throw new ApiException(ApiStatus.UNAUTHORIZED, "Regional admin not authorized!");
			}
			if (api.getCompanyId() != null) {
				Company company = fetchEntity(api.getCompanyId(), Company.class);
				PermissionsUtil.checkUserIfCompanyEnrolled(company.getUsers().stream().toList(), authUser);
			}
		}

		ConversionFactor entity = api.getId() != null
				? fetch(api.getId())
				: new ConversionFactor();

		entity.setInputSemiProduct(fetchEntity(api.getInputSemiProductId(), SemiProduct.class));
		entity.setOutputSemiProduct(fetchEntity(api.getOutputSemiProductId(), SemiProduct.class));
		entity.setFactor(api.getFactor());
		entity.setNotes(api.getNotes());
		entity.setEnabled(api.getEnabled() == null || api.getEnabled());
		entity.setCompany(api.getCompanyId() != null
				? fetchEntity(api.getCompanyId(), Company.class)
				: null);

		if (entity.getId() == null) {
			em.persist(entity);
		}

		return new ApiBaseEntity(entity);
	}

	private void validar(ApiConversionFactor api) throws ApiException {

		if (api.getInputSemiProductId() == null || api.getOutputSemiProductId() == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST,
					"A conversion factor needs both the input and the output semi-product");
		}

		if (api.getInputSemiProductId().equals(api.getOutputSemiProductId())) {
			throw new ApiException(ApiStatus.INVALID_REQUEST,
					"A semi-product cannot convert into itself");
		}

		if (api.getFactor() == null || api.getFactor().signum() <= 0) {
			throw new ApiException(ApiStatus.INVALID_REQUEST,
					"The factor must be greater than zero");
		}
	}

	@Transactional
	public void delete(Long id) throws ApiException {
		em.remove(fetch(id));
	}

	/**
	 * Cada servicio del proyecto define su propio ayudante de este tipo; se sigue la
	 * convención existente en vez de introducir una excepción aislada.
	 */
	private <E> E fetchEntity(Long id, Class<E> entityClass) throws ApiException {

		E entity = Queries.get(em, entityClass, id);

		if (entity == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST,
					"Invalid " + entityClass.getSimpleName() + " ID");
		}

		return entity;
	}

	private ConversionFactor fetch(Long id) throws ApiException {

		ConversionFactor entity = em.find(ConversionFactor.class, id);

		if (entity == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Invalid conversion factor ID");
		}

		return entity;
	}

	static ApiConversionFactor toApi(ConversionFactor entity) {

		ApiConversionFactor api = new ApiConversionFactor();
		api.setId(entity.getId());
		api.setFactor(entity.getFactor());
		api.setNotes(entity.getNotes());
		api.setEnabled(entity.getEnabled());

		if (entity.getInputSemiProduct() != null) {
			api.setInputSemiProductId(entity.getInputSemiProduct().getId());
			api.setInputSemiProductName(entity.getInputSemiProduct().getName());
		}

		if (entity.getOutputSemiProduct() != null) {
			api.setOutputSemiProductId(entity.getOutputSemiProduct().getId());
			api.setOutputSemiProductName(entity.getOutputSemiProduct().getName());
		}

		if (entity.getCompany() != null) {
			api.setCompanyId(entity.getCompany().getId());
		}

		return api;
	}
}
