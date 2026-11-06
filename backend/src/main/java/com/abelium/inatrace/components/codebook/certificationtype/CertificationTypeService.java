package com.abelium.inatrace.components.codebook.certificationtype;

import com.abelium.inatrace.api.ApiBaseEntity;
import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.codebook.certificationtype.api.ApiCertificationType;
import com.abelium.inatrace.components.common.BaseService;
import com.abelium.inatrace.db.entities.codebook.CertificationType;
import com.abelium.inatrace.tools.Queries;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.types.UserRole;
import jakarta.transaction.Transactional;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Catálogo de sellos y certificaciones.
 *
 * <p>Sustituye a la lista fija que vivía en el código del frontend. El código de cada tipo es
 * el que queda guardado en las certificaciones, así que cambiarlo rompería los registros
 * existentes: por eso no se permite editarlo.</p>
 */
@Lazy
@Service
public class CertificationTypeService extends BaseService {

	/** Los que se ofrecen al registrar una certificación, en orden de presentación. */
	public List<ApiCertificationType> getActiveCertificationTypes() {

		return em.createQuery(
						"SELECT ct FROM CertificationType ct "
								+ "WHERE ct.enabled IS NULL OR ct.enabled = TRUE "
								+ "ORDER BY ct.sortOrder ASC, ct.label ASC",
						CertificationType.class)
				.getResultList()
				.stream()
				.map(CertificationTypeMapper::toApiCertificationType)
				.collect(Collectors.toList());
	}

	/** Todos, incluidos los retirados, para la pantalla de administración. */
	public List<ApiCertificationType> getAllCertificationTypes() {

		return em.createQuery(
						"SELECT ct FROM CertificationType ct ORDER BY ct.sortOrder ASC, ct.label ASC",
						CertificationType.class)
				.getResultList()
				.stream()
				.map(CertificationTypeMapper::toApiCertificationType)
				.collect(Collectors.toList());
	}

	@Transactional
	public ApiBaseEntity createOrUpdate(CustomUserDetails authUser, ApiCertificationType api) throws ApiException {

		if (api.getLabel() == null || api.getLabel().isBlank()) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "A certification type needs a name");
		}

		CertificationType entity;

		if (api.getId() != null) {
			// Editing is not permitted for Regional admin (as in the other codebooks)
			if (authUser.getUserRole() == UserRole.REGIONAL_ADMIN) {
				throw new ApiException(ApiStatus.UNAUTHORIZED, "Regional admin not authorized!");
			}
			entity = fetch(api.getId());
			// El código no se toca al editar: es lo que guardan las certificaciones ya
			// registradas, y cambiarlo las dejaría huérfanas.
		} else {

			if (api.getCode() == null || api.getCode().isBlank()) {
				throw new ApiException(ApiStatus.INVALID_REQUEST, "A certification type needs a code");
			}

			validarCodigoLibre(api.getCode());
			entity = new CertificationType();
			entity.setCode(api.getCode());
		}

		entity.setLabel(api.getLabel());
		entity.setDescription(api.getDescription());
		entity.setLogoUrl(api.getLogoUrl());
		entity.setEnabled(api.getEnabled() == null || api.getEnabled());
		entity.setSortOrder(api.getSortOrder() != null ? api.getSortOrder() : 0);

		if (entity.getId() == null) {
			em.persist(entity);
		}

		return new ApiBaseEntity(entity);
	}

	private void validarCodigoLibre(String code) throws ApiException {

		Long existentes = em.createQuery(
						"SELECT COUNT(ct) FROM CertificationType ct WHERE ct.code = :code", Long.class)
				.setParameter("code", code)
				.getSingleResult();

		if (existentes != null && existentes > 0) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Certification type code already in use: " + code);
		}
	}

	/**
	 * Retira un tipo del catálogo en vez de borrarlo cuando ya hay certificaciones que lo
	 * usan: borrarlo dejaría esos registros apuntando a un sello inexistente.
	 */
	@Transactional
	public void delete(Long id) throws ApiException {

		CertificationType entity = fetch(id);

		Long enUso = em.createQuery(
						"SELECT COUNT(c) FROM UserCustomerCertification c WHERE c.type = :code", Long.class)
				.setParameter("code", entity.getCode())
				.getSingleResult();

		if (enUso != null && enUso > 0) {
			throw new ApiException(ApiStatus.INVALID_REQUEST,
					"This certification type is in use by " + enUso + " record(s). Disable it instead of deleting it.");
		}

		em.remove(entity);
	}

	private CertificationType fetch(Long id) throws ApiException {

		CertificationType entity = Queries.get(em, CertificationType.class, id);

		if (entity == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Invalid certification type ID");
		}

		return entity;
	}
}
