package com.abelium.inatrace.components.gis;

import com.abelium.inatrace.api.ApiResponse;
import com.abelium.inatrace.api.errors.ApiException;
import com.abelium.inatrace.components.company.api.ApiPlot;
import com.abelium.inatrace.components.gis.api.ApiGisStatus;
import com.abelium.inatrace.security.service.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * Consulta del sistema geoespacial de la institución.
 *
 * <p>Solo lee: las parcelas que devuelve son candidatas, y se incorporan guardándolas por
 * el camino habitual de edición del productor.
 */
@RestController
@RequestMapping("/chain/gis")
public class GisController {

	private final GisService gisService;

	@Autowired
	public GisController(GisService gisService) {
		this.gisService = gisService;
	}

	@GetMapping("status")
	@Operation(summary = "Whether this instance has a geospatial integration active.")
	public ApiResponse<ApiGisStatus> getStatus() {
		return new ApiResponse<>(gisService.getStatus());
	}

	@GetMapping("plots")
	@Operation(summary = "Plots of a producer in the institution's geospatial system, as INATrace plots.")
	public ApiResponse<List<ApiPlot>> getPlotsByProducer(
			@Valid @Parameter(description = "Producer code in the external system", required = true)
			@RequestParam("producerCode") String producerCode,
			@Parameter(description = "Company the plots are imported for", required = true)
			@RequestParam("companyId") Long companyId,
			@AuthenticationPrincipal CustomUserDetails authUser) throws ApiException {

		return new ApiResponse<>(gisService.findPlotsByProducer(producerCode, companyId, authUser));
	}
}
