package com.abelium.inatrace.components.conversion.api;

import com.abelium.inatrace.api.ApiBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/**
 * Factor de conversión entre dos productos intermedios.
 */
@Validated
public class ApiConversionFactor extends ApiBaseEntity {

	@Schema(description = "Id of the semi-product that goes in")
	@NotNull
	private Long inputSemiProductId;

	@Schema(description = "Name of the semi-product that goes in")
	private String inputSemiProductName;

	@Schema(description = "Id of the semi-product that comes out")
	@NotNull
	private Long outputSemiProductId;

	@Schema(description = "Name of the semi-product that comes out")
	private String outputSemiProductName;

	@Schema(description = "How much comes out per unit that goes in")
	@NotNull
	private BigDecimal factor;

	@Schema(description = "Company this factor belongs to. Empty means it applies to all")
	private Long companyId;

	@Schema(description = "Free notes, for instance the source of the figure")
	private String notes;

	@Schema(description = "Whether the factor is in use")
	private Boolean enabled;

	public Long getInputSemiProductId() { return inputSemiProductId; }
	public void setInputSemiProductId(Long inputSemiProductId) { this.inputSemiProductId = inputSemiProductId; }

	public String getInputSemiProductName() { return inputSemiProductName; }
	public void setInputSemiProductName(String inputSemiProductName) { this.inputSemiProductName = inputSemiProductName; }

	public Long getOutputSemiProductId() { return outputSemiProductId; }
	public void setOutputSemiProductId(Long outputSemiProductId) { this.outputSemiProductId = outputSemiProductId; }

	public String getOutputSemiProductName() { return outputSemiProductName; }
	public void setOutputSemiProductName(String outputSemiProductName) { this.outputSemiProductName = outputSemiProductName; }

	public BigDecimal getFactor() { return factor; }
	public void setFactor(BigDecimal factor) { this.factor = factor; }

	public Long getCompanyId() { return companyId; }
	public void setCompanyId(Long companyId) { this.companyId = companyId; }

	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }

	public Boolean getEnabled() { return enabled; }
	public void setEnabled(Boolean enabled) { this.enabled = enabled; }
}
