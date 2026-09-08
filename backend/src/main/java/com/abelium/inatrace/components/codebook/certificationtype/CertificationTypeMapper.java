package com.abelium.inatrace.components.codebook.certificationtype;

import com.abelium.inatrace.components.codebook.certificationtype.api.ApiCertificationType;
import com.abelium.inatrace.db.entities.codebook.CertificationType;

/**
 * Mapper for CertificationType entity.
 */
public final class CertificationTypeMapper {

	private CertificationTypeMapper() {
		throw new IllegalStateException("Utility class");
	}

	public static ApiCertificationType toApiCertificationType(CertificationType entity) {

		ApiCertificationType api = new ApiCertificationType();
		api.setId(entity.getId());
		api.setCode(entity.getCode());
		api.setLabel(entity.getLabel());
		api.setDescription(entity.getDescription());
		api.setLogoUrl(entity.getLogoUrl());
		api.setEnabled(entity.getEnabled());
		api.setSortOrder(entity.getSortOrder());

		return api;
	}
}
