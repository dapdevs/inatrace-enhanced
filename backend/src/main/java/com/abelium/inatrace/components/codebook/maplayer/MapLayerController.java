package com.abelium.inatrace.components.codebook.maplayer;

import com.abelium.inatrace.api.*;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.codebook.maplayer.api.ApiMapLayer;
import com.abelium.inatrace.security.service.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * REST controller for the configurable map layer catalog.
 */
@RestController
@RequestMapping("/chain/map-layer")
public class MapLayerController {

	private final MapLayerService mapLayerService;

	@Autowired
	public MapLayerController(MapLayerService mapLayerService) {
		this.mapLayerService = mapLayerService;
	}

	@GetMapping("list")
	@Operation(summary = "Get a paginated list of map layers.")
	public ApiPaginatedResponse<ApiMapLayer> getMapLayerList(@Valid ApiPaginatedRequest request) {

		return new ApiPaginatedResponse<>(mapLayerService.getMapLayerList(request));
	}

	@GetMapping("active")
	@Operation(summary = "Get the enabled map layers in display order, for rendering on the map.")
	public ApiResponse<List<ApiMapLayer>> getActiveMapLayers() {

		return new ApiResponse<>(mapLayerService.getActiveMapLayers());
	}

	@GetMapping("{id}")
	@Operation(summary = "Get a single map layer with the provided ID.")
	public ApiResponse<ApiMapLayer> getMapLayer(
			@Valid @Parameter(description = "Map layer ID", required = true) @PathVariable("id") Long id) throws ApiException {

		return new ApiResponse<>(mapLayerService.getMapLayer(id));
	}

	@PutMapping
	@PreAuthorize("hasAnyAuthority('SYSTEM_ADMIN', 'REGIONAL_ADMIN')")
	@Operation(summary = "Create or update a map layer. If ID is provided, the entity with the provided ID is updated.")
	public ApiResponse<ApiBaseEntity> createOrUpdateMapLayer(
			@AuthenticationPrincipal CustomUserDetails authUser,
			@Valid @RequestBody ApiMapLayer apiMapLayer) throws ApiException {

		return new ApiResponse<>(mapLayerService.createOrUpdateMapLayer(authUser, apiMapLayer));
	}

	@DeleteMapping("{id}")
	@PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
	@Operation(summary = "Deletes a map layer with the provided ID.")
	public ApiDefaultResponse deleteMapLayer(
			@Valid @Parameter(description = "Map layer ID", required = true) @PathVariable("id") Long id) throws ApiException {

		mapLayerService.deleteMapLayer(id);
		return new ApiDefaultResponse();
	}
}
