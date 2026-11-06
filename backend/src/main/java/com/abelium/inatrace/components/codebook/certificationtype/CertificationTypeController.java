package com.abelium.inatrace.components.codebook.certificationtype;

import com.abelium.inatrace.api.ApiBaseEntity;
import com.abelium.inatrace.api.ApiDefaultResponse;
import com.abelium.inatrace.api.ApiResponse;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.codebook.certificationtype.api.ApiCertificationType;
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
 * REST controller for the certification type catalog.
 */
@RestController
@RequestMapping("/chain/certification-type")
public class CertificationTypeController {

	private final CertificationTypeService certificationTypeService;

	@Autowired
	public CertificationTypeController(CertificationTypeService certificationTypeService) {
		this.certificationTypeService = certificationTypeService;
	}

	@GetMapping("active")
	@Operation(summary = "Certification types offered when registering a certification.")
	public ApiResponse<List<ApiCertificationType>> getActive() {
		return new ApiResponse<>(certificationTypeService.getActiveCertificationTypes());
	}

	@GetMapping("list")
	@Operation(summary = "All certification types, including retired ones.")
	public ApiResponse<List<ApiCertificationType>> getAll() {
		return new ApiResponse<>(certificationTypeService.getAllCertificationTypes());
	}

	@PutMapping
	@PreAuthorize("hasAnyAuthority('SYSTEM_ADMIN', 'REGIONAL_ADMIN')")
	@Operation(summary = "Create or update a certification type. The code cannot be changed once created.")
	public ApiResponse<ApiBaseEntity> createOrUpdate(
			@AuthenticationPrincipal CustomUserDetails authUser,
			@Valid @RequestBody ApiCertificationType apiCertificationType) throws ApiException {

		return new ApiResponse<>(certificationTypeService.createOrUpdate(authUser, apiCertificationType));
	}

	@DeleteMapping("{id}")
	@PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
	@Operation(summary = "Delete a certification type that is not in use.")
	public ApiDefaultResponse delete(
			@Valid @Parameter(description = "Certification type ID", required = true) @PathVariable("id") Long id) throws ApiException {

		certificationTypeService.delete(id);
		return new ApiDefaultResponse();
	}
}
