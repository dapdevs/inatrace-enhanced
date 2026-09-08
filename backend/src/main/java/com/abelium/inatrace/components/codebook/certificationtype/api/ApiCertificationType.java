package com.abelium.inatrace.components.codebook.certificationtype.api;

import com.abelium.inatrace.api.ApiCodebookBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;

/**
 * Certification type API model.
 */
@Validated
public class ApiCertificationType extends ApiCodebookBaseEntity {

	@Schema(description = "What the certification means")
	private String description;

	@Schema(description = "Address of the seal image, shown next to the producer")
	private String logoUrl;

	@Schema(description = "Whether the type is offered when registering a certification")
	private Boolean enabled;

	@Schema(description = "Display order")
	private Integer sortOrder;

	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }

	public String getLogoUrl() { return logoUrl; }
	public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

	public Boolean getEnabled() { return enabled; }
	public void setEnabled(Boolean enabled) { this.enabled = enabled; }

	public Integer getSortOrder() { return sortOrder; }
	public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
