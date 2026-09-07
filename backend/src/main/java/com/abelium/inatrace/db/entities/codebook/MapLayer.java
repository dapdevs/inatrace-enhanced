package com.abelium.inatrace.db.entities.codebook;

import com.abelium.inatrace.api.types.Lengths;
import com.abelium.inatrace.db.base.CodebookBaseEntity;
import com.abelium.inatrace.types.MapLayerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * Codebook entity for configurable geospatial map layers.
 *
 * <p>Lets an institution register external geospatial sources (deforestation,
 * forest cover, protected areas, ...) without code changes, which is the point
 * of the forest monitoring requirement: new sources are data, not development.</p>
 */
@Entity
public class MapLayer extends CodebookBaseEntity {

	@Enumerated(EnumType.STRING)
	@Column(length = Lengths.ENUM, nullable = false)
	private MapLayerType type;

	/**
	 * Endpoint of the service. For XYZ layers this is the tile template.
	 */
	@Column(columnDefinition = "TEXT")
	private String url;

	/**
	 * Name of the layer inside the service. Required for WMS.
	 */
	@Column
	private String layerName;

	@Column(columnDefinition = "TEXT")
	private String description;

	/**
	 * Credit line shown on the map, as required by most public data providers.
	 */
	@Column
	private String attribution;

	/**
	 * Rendering opacity between 0 and 1.
	 */
	@Column
	private Double opacity;

	/**
	 * Whether the layer starts switched on when the map opens.
	 */
	@Column
	private Boolean visibleByDefault;

	/**
	 * Whether the layer is offered at all. Lets an institution retire a source
	 * without losing its configuration.
	 */
	@Column
	private Boolean enabled;

	@Column
	private Integer sortOrder;

	public MapLayer() {
		super();
	}

	public MapLayer(String code, String label) {
		super(code, label);
	}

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
