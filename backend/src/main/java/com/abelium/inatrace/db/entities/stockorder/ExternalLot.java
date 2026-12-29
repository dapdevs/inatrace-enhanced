package com.abelium.inatrace.db.entities.stockorder;

import com.abelium.inatrace.db.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Lote del sistema de la institución (Coffee Search en ANACAFÉ) que ya se usó en alguna
 * entrega. Varias entregas pueden tomar partes de un mismo lote.
 *
 * <p>Guarda lo que hace falta para controlar que entre todas no pasen de lo que el lote tiene,
 * sin volver a consultar a la institución, y es la fila que se bloquea mientras se guarda una
 * entrega para que dos personas no tomen el mismo café a la vez.</p>
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "UK_ExternalLot_source_code", columnNames = {"source", "code"}))
public class ExternalLot extends BaseEntity {

	@Column(nullable = false, length = 32)
	private String source;

	@Column(nullable = false, length = 64)
	private String code;

	@Column(nullable = false, precision = 19, scale = 4)
	private BigDecimal totalKilos;

	/** Códigos de los productores del lote, separados por saltos de línea. */
	@Column(columnDefinition = "TEXT")
	private String producerCodes;

	public String getSource() { return source; }
	public void setSource(String source) { this.source = source; }

	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }

	public BigDecimal getTotalKilos() { return totalKilos; }
	public void setTotalKilos(BigDecimal totalKilos) { this.totalKilos = totalKilos; }

	public List<String> getProducerCodes() {
		return producerCodes == null || producerCodes.isEmpty() ? List.of() : Arrays.asList(producerCodes.split("\n"));
	}
	public void setProducerCodes(List<String> codes) { this.producerCodes = String.join("\n", codes); }
}
