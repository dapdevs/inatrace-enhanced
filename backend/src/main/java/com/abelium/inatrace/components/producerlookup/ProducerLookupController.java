package com.abelium.inatrace.components.producerlookup;

import com.abelium.inatrace.api.ApiResponse;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.gis.api.ApiGisStatus;
import com.abelium.inatrace.components.producerlookup.api.ApiProducerCandidate;
import com.abelium.inatrace.security.service.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Productores del sistema de la institución (Coffee Search en ANACAFÉ). Solo lectura. */
@RestController
@RequestMapping("/chain/producer-lookup")
public class ProducerLookupController {

	private final ProducerLookupService producerLookupService;

	public ProducerLookupController(ProducerLookupService producerLookupService) {
		this.producerLookupService = producerLookupService;
	}

	@GetMapping("status")
	@Operation(operationId = "getProducerLookupStatus", summary = "Whether this instance can look up producers in the institution's system.")
	public ApiResponse<ApiGisStatus> getStatus() {
		return new ApiResponse<>(producerLookupService.getStatus());
	}

	@GetMapping
	@Operation(operationId = "findProducerByAffiliateCode", summary = "A producer of the institution's system by code, ready to review and register.")
	public ApiResponse<ApiProducerCandidate> find(
			@Parameter(description = "Producer code in the institution", required = true)
			@RequestParam("affiliateCode") String affiliateCode,
			@Parameter(description = "Company the producer would be added to", required = true)
			@RequestParam("companyId") Long companyId,
			@AuthenticationPrincipal CustomUserDetails authUser) throws ApiException {

		return new ApiResponse<>(producerLookupService.find(affiliateCode, companyId, authUser));
	}
}
