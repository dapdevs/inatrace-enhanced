package com.abelium.inatrace.components.conversion;

import com.abelium.inatrace.api.ApiBaseEntity;
import com.abelium.inatrace.api.ApiDefaultResponse;
import com.abelium.inatrace.api.ApiResponse;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.conversion.api.ApiConversionEstimate;
import com.abelium.inatrace.components.conversion.api.ApiConversionFactor;
import com.abelium.inatrace.security.service.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;

/**
 * Factores de conversión y cálculo de rendimientos.
 */
@RestController
@RequestMapping("/chain/conversion")
public class ConversionController {

	private final ConversionService conversionService;

	@Autowired
	public ConversionController(ConversionService conversionService) {
		this.conversionService = conversionService;
	}

	@GetMapping("factors")
	@Operation(summary = "Conversion factors available, optionally narrowed to one company.")
	public ApiResponse<List<ApiConversionFactor>> getFactors(
			@Parameter(description = "Company id") @RequestParam(value = "companyId", required = false) Long companyId,
			@AuthenticationPrincipal CustomUserDetails authUser) throws ApiException {

		return new ApiResponse<>(conversionService.getConversionFactors(companyId, authUser));
	}

	@GetMapping("estimate")
	@Operation(summary = "Expected output for a given input, and the yield obtained when the actual output is known.")
	public ApiResponse<ApiConversionEstimate> estimate(
			@RequestParam("inputSemiProductId") Long inputSemiProductId,
			@RequestParam("outputSemiProductId") Long outputSemiProductId,
			@RequestParam("inputQuantity") BigDecimal inputQuantity,
			@RequestParam(value = "actualOutputQuantity", required = false) BigDecimal actualOutputQuantity,
			@RequestParam(value = "companyId", required = false) Long companyId,
			@AuthenticationPrincipal CustomUserDetails authUser) throws ApiException {

		return new ApiResponse<>(conversionService.estimate(
				inputSemiProductId, outputSemiProductId, inputQuantity, actualOutputQuantity, companyId, authUser));
	}

	@PutMapping("factors")
	@PreAuthorize("hasAnyAuthority('SYSTEM_ADMIN', 'REGIONAL_ADMIN')")
	@Operation(summary = "Create or update a conversion factor.")
	public ApiResponse<ApiBaseEntity> createOrUpdate(
			@AuthenticationPrincipal CustomUserDetails authUser,
			@Valid @RequestBody ApiConversionFactor apiConversionFactor) throws ApiException {

		return new ApiResponse<>(conversionService.createOrUpdate(authUser, apiConversionFactor));
	}

	@DeleteMapping("factors/{id}")
	@PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
	@Operation(summary = "Delete a conversion factor.")
	public ApiDefaultResponse delete(
			@Valid @Parameter(description = "Conversion factor ID", required = true) @PathVariable("id") Long id) throws ApiException {

		conversionService.delete(id);
		return new ApiDefaultResponse();
	}
}
