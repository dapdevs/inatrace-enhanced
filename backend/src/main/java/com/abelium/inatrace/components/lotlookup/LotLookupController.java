package com.abelium.inatrace.components.lotlookup;

import com.abelium.inatrace.api.ApiResponse;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.gis.api.ApiGisStatus;
import com.abelium.inatrace.components.lotlookup.api.ApiLotCandidate;
import com.abelium.inatrace.security.service.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Lotes de café del sistema de la institución (Coffee Search en ANACAFÉ). Solo lectura. */
@RestController
@RequestMapping("/chain/lot-lookup")
public class LotLookupController {

	private final LotLookupService lotLookupService;

	public LotLookupController(LotLookupService lotLookupService) {
		this.lotLookupService = lotLookupService;
	}

	@GetMapping("status")
	@Operation(operationId = "getLotLookupStatus", summary = "Whether this instance can look up coffee lots in the institution's system.")
	public ApiResponse<ApiGisStatus> getStatus() {
		return new ApiResponse<>(lotLookupService.getStatus());
	}

	@GetMapping
	@Operation(operationId = "findAvailableLots", summary = "Lots the institution offers for a registered farmer, with what is left of each one.")
	public ApiResponse<List<ApiLotCandidate>> find(
			@Parameter(description = "Farmer registered in INATrace", required = true)
			@RequestParam("userCustomerId") Long userCustomerId,
			@AuthenticationPrincipal CustomUserDetails authUser) throws ApiException {

		return new ApiResponse<>(lotLookupService.findAvailable(userCustomerId, authUser));
	}
}
