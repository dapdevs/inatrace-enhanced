package com.abelium.inatrace.components.integrations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Lote de café tal como lo ofrece el sistema de una institución, antes de registrarlo en
 * INATrace como entrega.
 */
public class ApiExternalLot {

	/** Estado en que está el café del lote. */
	public enum CoffeeState { CHERRY, PARCHMENT, GREEN }

	private String code;
	/** Códigos de los productores (o unidades productivas) de donde salió el café. */
	private List<String> producerCodes = new ArrayList<>();
	private CoffeeState coffeeState;
	/** Especie, tal como la informa la institución. Opcional. */
	private String species;
	private BigDecimal quantity;
	private String unit;
	private BigDecimal kilosPerUnit;
	private LocalDate productionDate;
	/** Hasta cuándo se ofrece. Nulo si no vence. */
	private LocalDate expiresOn;
	/** Falso si ya se vendió o se dio de baja. */
	private boolean available;

	/** Peso total del lote en kilos, o nulo si falta algún dato para calcularlo. */
	public BigDecimal totalKilos() {
		return quantity == null || kilosPerUnit == null ? null : quantity.multiply(kilosPerUnit);
	}

	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }

	public List<String> getProducerCodes() { return producerCodes; }
	public void setProducerCodes(List<String> producerCodes) { this.producerCodes = producerCodes; }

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

	public LocalDate getProductionDate() { return productionDate; }
	public void setProductionDate(LocalDate productionDate) { this.productionDate = productionDate; }

	public LocalDate getExpiresOn() { return expiresOn; }
	public void setExpiresOn(LocalDate expiresOn) { this.expiresOn = expiresOn; }

	public boolean isAvailable() { return available; }
	public void setAvailable(boolean available) { this.available = available; }
}
