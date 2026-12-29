package com.abelium.inatrace.components.lotlookup.api;

import com.abelium.inatrace.components.integrations.ApiExternalLot.CoffeeState;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Lote de la institución que se puede registrar como entrega. */
public class ApiLotCandidate {

	@Schema(description = "Lot code in the institution")
	private String code;

	@Schema(description = "State of the coffee in the lot")
	private CoffeeState coffeeState;

	@Schema(description = "Coffee species, as informed by the institution")
	private String species;

	@Schema(description = "Quantity, in the unit of the lot")
	private BigDecimal quantity;

	@Schema(description = "Unit of the lot")
	private String unit;

	@Schema(description = "Weight in kilograms of one unit")
	private BigDecimal kilosPerUnit;

	@Schema(description = "Kilograms of the lot not yet used in a delivery")
	private BigDecimal remainingKilos;

	@Schema(description = "Production date")
	private LocalDate productionDate;

	@Schema(description = "Last day the lot is offered")
	private LocalDate expiresOn;

	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }

	public CoffeeState getCoffeeState() { return coffeeState; }
	public void setCoffeeState(CoffeeState coffeeState) { this.coffeeState = coffeeState; }

	public String getSpecies() { return species; }
	public void setSpecies(String species) { this.species = species; }

	public BigDecimal getQuantity() { return quantity; }
	public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }

	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }

	public BigDecimal getKilosPerUnit() { return kilosPerUnit; }
	public void setKilosPerUnit(BigDecimal kilosPerUnit) { this.kilosPerUnit = kilosPerUnit; }

	public BigDecimal getRemainingKilos() { return remainingKilos; }
	public void setRemainingKilos(BigDecimal remainingKilos) { this.remainingKilos = remainingKilos; }

	public LocalDate getProductionDate() { return productionDate; }
	public void setProductionDate(LocalDate productionDate) { this.productionDate = productionDate; }

	public LocalDate getExpiresOn() { return expiresOn; }
	public void setExpiresOn(LocalDate expiresOn) { this.expiresOn = expiresOn; }
}
