package com.abelium.inatrace.components.codebook.maplayer.api;

import com.abelium.inatrace.api.ApiCodebookBaseEntity;
import com.abelium.inatrace.types.MapLayerType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

/**
 * Map layer API model.
 */
@Validated
public class ApiMapLayer extends ApiCodebookBaseEntity {

	@Schema(description = "Type of the backing geospatial service")
	@NotNull
	private MapLayerType type;

	@Schema(description = "Service endpoint. For XYZ layers, the tile template")
	@NotNull
	private String url;

	@Schema(description = "Name of the layer inside the service. Required for WMS")
	private String layerName;

	@Schema(description = "Free text description shown to the user")
	private String description;

	@Schema(description = "Credit line shown on the map")
	private String attribution;

	@Schema(description = "Rendering opacity, between 0 and 1")
	@DecimalMin("0.0")
	@DecimalMax("1.0")
	private Double opacity;

	@Schema(description = "Whether the layer starts switched on")
	private Boolean visibleByDefault;

	@Schema(description = "Whether the layer is offered at all")
	private Boolean enabled;

	@Schema(description = "Display order in the layer control")
	private Integer sortOrder;

	public MapLayerType getType() {
		return type;
	}

	public void setType(MapLayerType type) {
		this.type = type;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public String getLayerName() {
		return layerName;
	}

	public void setLayerName(String layerName) {
		this.layerName = layerName;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getAttribution() {
		return attribution;
	}

	public void setAttribution(String attribution) {
		this.attribution = attribution;
	}

	public Double getOpacity() {
		return opacity;
	}

	public void setOpacity(Double opacity) {
		this.opacity = opacity;
	}

	public Boolean getVisibleByDefault() {
		return visibleByDefault;
	}

	public void setVisibleByDefault(Boolean visibleByDefault) {
		this.visibleByDefault = visibleByDefault;
	}

	public Boolean getEnabled() {
		return enabled;
	}

	public void setEnabled(Boolean enabled) {
		this.enabled = enabled;
	}

	public Integer getSortOrder() {
		return sortOrder;
	}

	public void setSortOrder(Integer sortOrder) {
		this.sortOrder = sortOrder;
	}
}
