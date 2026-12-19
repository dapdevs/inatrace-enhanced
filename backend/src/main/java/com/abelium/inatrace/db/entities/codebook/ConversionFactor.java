package com.abelium.inatrace.db.entities.codebook;

import com.abelium.inatrace.db.base.BaseEntity;
import com.abelium.inatrace.db.entities.company.Company;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;

/**
 * Factor de conversión entre dos productos intermedios de la cadena.
 *
 * <p>Responde a cuánto sale de lo que entra: de cien kilos de café cereza, cuántos de
 * pergamino; de esos, cuántos de oro. Son <b>datos de la institución</b>, no reglas escritas
 * en el código: cada una tiene los suyos y cambian con el tiempo.</p>
 *
 * <p>El factor es por peso: si los dos productos se miden en unidades distintas, la cuenta usa
 * el peso de cada unidad. Si una institución necesitara factores distintos por temporada o por
 * variedad, este es el sitio donde añadir esa dimensión.</p>
 */
@Entity
public class ConversionFactor extends BaseEntity {

	@ManyToOne(optional = false)
	private SemiProduct inputSemiProduct;

	@ManyToOne(optional = false)
	private SemiProduct outputSemiProduct;

	/**
	 * Cuánto se obtiene por cada unidad que entra. Un factor de 0,20 significa que de cien
	 * kilos de entrada salen veinte de salida.
	 */
	@Column(nullable = false, precision = 19, scale = 6)
	private BigDecimal factor;

	/**
	 * Institución a la que pertenece el factor. Nulo significa que aplica a todas, lo que
	 * permite sembrar valores de referencia y que cada una los afine.
	 */
	@ManyToOne
	private Company company;

	@Column(columnDefinition = "TEXT")
	private String notes;

	@Column
	private Boolean enabled;

	public SemiProduct getInputSemiProduct() { return inputSemiProduct; }
	public void setInputSemiProduct(SemiProduct inputSemiProduct) { this.inputSemiProduct = inputSemiProduct; }

	public SemiProduct getOutputSemiProduct() { return outputSemiProduct; }
	public void setOutputSemiProduct(SemiProduct outputSemiProduct) { this.outputSemiProduct = outputSemiProduct; }

	public BigDecimal getFactor() { return factor; }
	public void setFactor(BigDecimal factor) { this.factor = factor; }

	public Company getCompany() { return company; }
	public void setCompany(Company company) { this.company = company; }

	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }

	public Boolean getEnabled() { return enabled; }
	public void setEnabled(Boolean enabled) { this.enabled = enabled; }
}
