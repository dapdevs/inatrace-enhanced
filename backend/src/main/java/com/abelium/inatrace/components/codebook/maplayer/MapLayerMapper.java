package com.abelium.inatrace.components.codebook.maplayer;

import com.abelium.inatrace.components.codebook.maplayer.api.ApiMapLayer;
import com.abelium.inatrace.db.entities.codebook.MapLayer;

/**
 * Mapper for MapLayer entity.
 */
public final class MapLayerMapper {

	private MapLayerMapper() {
		throw new IllegalStateException("Utility class");
	}

	public static ApiMapLayer toApiMapLayer(MapLayer entity) {

		ApiMapLayer apiMapLayer = new ApiMapLayer();
		apiMapLayer.setId(entity.getId());
		apiMapLayer.setCode(entity.getCode());
		apiMapLayer.setLabel(entity.getLabel());
		apiMapLayer.setType(entity.getType());
		apiMapLayer.setUrl(entity.getUrl());
		apiMapLayer.setLayerName(entity.getLayerName());
		apiMapLayer.setDescription(entity.getDescription());
		apiMapLayer.setAttribution(entity.getAttribution());
		apiMapLayer.setOpacity(entity.getOpacity());
		apiMapLayer.setVisibleByDefault(entity.getVisibleByDefault());
		apiMapLayer.setEnabled(entity.getEnabled());
		apiMapLayer.setSortOrder(entity.getSortOrder());

		return apiMapLayer;
	}
}
