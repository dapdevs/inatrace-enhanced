package com.abelium.inatrace.components.codebook.maplayer;

import com.abelium.inatrace.api.ApiBaseEntity;
import com.abelium.inatrace.api.ApiPaginatedList;
import com.abelium.inatrace.api.ApiPaginatedRequest;
import com.abelium.inatrace.api.ApiStatus;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.codebook.maplayer.api.ApiMapLayer;
import com.abelium.inatrace.components.common.BaseService;
import com.abelium.inatrace.db.entities.codebook.MapLayer;
import com.abelium.inatrace.tools.PaginationTools;
import com.abelium.inatrace.tools.Queries;
import com.abelium.inatrace.tools.QueryTools;
import com.abelium.inatrace.types.MapLayerType;
import com.abelium.inatrace.security.service.CustomUserDetails;
import com.abelium.inatrace.types.UserRole;
import jakarta.transaction.Transactional;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.torpedoquery.jakarta.jpa.Torpedo;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for map layer entity.
 *
 * <p>Unlike the other codebooks, editing is allowed for regional admins as well:
 * the whole point of the layer catalog is that the institution maintains its own
 * geospatial sources without a developer. Deletion stays restricted, so that a
 * layer referenced elsewhere cannot be removed by accident.</p>
 */
@Lazy
@Service
public class MapLayerService extends BaseService {

	public ApiPaginatedList<ApiMapLayer> getMapLayerList(ApiPaginatedRequest request) {

		return PaginationTools.createPaginatedResponse(em, request, () -> mapLayerQueryObject(request),
				MapLayerMapper::toApiMapLayer);
	}

	private MapLayer mapLayerQueryObject(ApiPaginatedRequest request) {

		MapLayer mapLayerProxy = Torpedo.from(MapLayer.class);

		switch (request.sortBy) {
			case "code":
				QueryTools.orderBy(request.sort, mapLayerProxy.getCode());
				break;
			case "label":
				QueryTools.orderBy(request.sort, mapLayerProxy.getLabel());
				break;
			case "type":
				QueryTools.orderBy(request.sort, mapLayerProxy.getType());
				break;
			case "sortOrder":
				QueryTools.orderBy(request.sort, mapLayerProxy.getSortOrder());
				break;
			default:
				QueryTools.orderBy(request.sort, mapLayerProxy.getId());
		}

		return mapLayerProxy;
	}

	/**
	 * Layers the map should offer: only the enabled ones, in display order.
	 */
	public List<ApiMapLayer> getActiveMapLayers() {

		return em.createQuery(
						"SELECT ml FROM MapLayer ml WHERE ml.enabled = TRUE ORDER BY ml.sortOrder ASC, ml.id ASC",
						MapLayer.class)
				.getResultList()
				.stream()
				.map(MapLayerMapper::toApiMapLayer)
				.collect(Collectors.toList());
	}

	public ApiMapLayer getMapLayer(Long id) throws ApiException {

		return MapLayerMapper.toApiMapLayer(fetchMapLayer(id));
	}

	@Transactional
	public ApiBaseEntity createOrUpdateMapLayer(CustomUserDetails authUser, ApiMapLayer apiMapLayer) throws ApiException {

		validate(apiMapLayer);

		MapLayer entity;

		if (apiMapLayer.getId() != null) {
			// Editing is not permitted for Regional admin (as in the other codebooks)
			if (authUser.getUserRole() == UserRole.REGIONAL_ADMIN) {
				throw new ApiException(ApiStatus.UNAUTHORIZED, "Regional admin not authorized!");
			}
			entity = fetchMapLayer(apiMapLayer.getId());
		} else {
			validateCodeIsFree(apiMapLayer.getCode());
			entity = new MapLayer();
			entity.setCode(apiMapLayer.getCode());
		}

		entity.setLabel(apiMapLayer.getLabel());
		entity.setType(apiMapLayer.getType());
		entity.setUrl(apiMapLayer.getUrl().trim());
		entity.setLayerName(apiMapLayer.getLayerName());
		entity.setDescription(apiMapLayer.getDescription());
		entity.setAttribution(apiMapLayer.getAttribution());
		entity.setOpacity(apiMapLayer.getOpacity() != null ? apiMapLayer.getOpacity() : 1.0);
		entity.setVisibleByDefault(apiMapLayer.getVisibleByDefault() != null && apiMapLayer.getVisibleByDefault());
		entity.setEnabled(apiMapLayer.getEnabled() == null || apiMapLayer.getEnabled());
		entity.setSortOrder(apiMapLayer.getSortOrder() != null ? apiMapLayer.getSortOrder() : 0);

		if (entity.getId() == null) {
			em.persist(entity);
		}

		return new ApiBaseEntity(entity);
	}

	/**
	 * Rejects entries the frontend would not be able to render.
	 */
	private void validate(ApiMapLayer apiMapLayer) throws ApiException {

		if (apiMapLayer.getUrl() == null || apiMapLayer.getUrl().isBlank()) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Map layer URL is required");
		}

		if (apiMapLayer.getType() == MapLayerType.WMS
				&& (apiMapLayer.getLayerName() == null || apiMapLayer.getLayerName().isBlank())) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Layer name is required for WMS layers");
		}

		if (apiMapLayer.getType() == MapLayerType.XYZ && !apiMapLayer.getUrl().contains("{z}")) {
			throw new ApiException(ApiStatus.INVALID_REQUEST,
					"XYZ layers expect a tile template containing {z}, {x} and {y}");
		}

		if (apiMapLayer.getOpacity() != null && (apiMapLayer.getOpacity() < 0.0 || apiMapLayer.getOpacity() > 1.0)) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Opacity must be between 0 and 1");
		}
	}

	private void validateCodeIsFree(String code) throws ApiException {

		Long existing = em.createQuery("SELECT COUNT(ml) FROM MapLayer ml WHERE ml.code = :code", Long.class)
				.setParameter("code", code)
				.getSingleResult();

		if (existing != null && existing > 0) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Map layer code already in use: " + code);
		}
	}

	@Transactional
	public void deleteMapLayer(Long id) throws ApiException {

		MapLayer mapLayer = fetchMapLayer(id);
		em.remove(mapLayer);
	}

	public MapLayer fetchMapLayer(Long id) throws ApiException {

		MapLayer mapLayer = Queries.get(em, MapLayer.class, id);
		if (mapLayer == null) {
			throw new ApiException(ApiStatus.INVALID_REQUEST, "Invalid map layer ID");
		}

		return mapLayer;
	}
}
