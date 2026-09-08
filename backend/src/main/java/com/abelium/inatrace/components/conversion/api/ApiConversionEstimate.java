package com.abelium.inatrace.components.conversion.api;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Resultado de un cálculo de conversión o de rendimiento.
 */
public class ApiConversionEstimate {

	@Schema(description = "Quantity that goes in")
	private BigDecimal inputQuantity;

	@Schema(description = "Factor applied")
	private BigDecimal factor;

	@Schema(description = "Quantity expected to come out")
	private BigDecimal expectedOutputQuantity;

	@Schema(description = "Quantity that actually came out, when it is known")
	private BigDecimal actualOutputQuantity;

	@Schema(description = "Actual yield, as output over input")
	private BigDecimal actualYield;

	@Schema(description = "Actual output over expected output. Below one means less than expected")
	private BigDecimal performance;

	@Schema(description = "Whether the factor came from the company or from the shared default")
	private Boolean companySpecific;

	public BigDecimal getInputQuantity() { return inputQuantity; }
	public void setInputQuantity(BigDecimal inputQuantity) { this.inputQuantity = inputQuantity; }

	public BigDecimal getFactor() { return factor; }
	public void setFactor(BigDecimal factor) { this.factor = factor; }

	public BigDecimal getExpectedOutputQuantity() { return expectedOutputQuantity; }
	public void setExpectedOutputQuantity(BigDecimal expectedOutputQuantity) { this.expectedOutputQuantity = expectedOutputQuantity; }

	public BigDecimal getActualOutputQuantity() { return actualOutputQuantity; }
	public void setActualOutputQuantity(BigDecimal actualOutputQuantity) { this.actualOutputQuantity = actualOutputQuantity; }

	public BigDecimal getActualYield() { return actualYield; }
	public void setActualYield(BigDecimal actualYield) { this.actualYield = actualYield; }

	public BigDecimal getPerformance() { return performance; }
	public void setPerformance(BigDecimal performance) { this.performance = performance; }

	public Boolean getCompanySpecific() { return companySpecific; }
	public void setCompanySpecific(Boolean companySpecific) { this.companySpecific = companySpecific; }
}
