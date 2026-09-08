package com.abelium.inatrace.db.entities.codebook;

import com.abelium.inatrace.db.base.CodebookBaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

/**
 * Sello o certificación que puede acreditar un productor o una empresa.
 *
 * <p>Antes era una lista fija escrita en el código del frontend, con cuatro opciones. Los
 * sellos y denominaciones de origen varían por país y por cadena, y aparecen otros nuevos,
 * así que añadir uno no debería exigir tocar código ni desplegar.</p>
 *
 * <p>El <b>código</b> es el que se guarda en cada certificación, de modo que los registros
 * existentes siguen siendo válidos: la migración siembra los cuatro valores que ya se usaban
 * con el mismo código que tenían.</p>
 */
@Entity
public class CertificationType extends CodebookBaseEntity {

	@Column(columnDefinition = "TEXT")
	private String description;

	/**
	 * Dirección de la imagen del sello, para mostrarlo junto al productor. Opcional: sin
	 * ella la certificación se muestra igual, solo que con su nombre.
	 */
	@Column(columnDefinition = "TEXT")
	private String logoUrl;

	@Column
	private Boolean enabled;

	@Column
	private Integer sortOrder;

	public CertificationType() {
		super();
	}

	public CertificationType(String code, String label) {
		super(code, label);
	}

	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }

	public String getLogoUrl() { return logoUrl; }
	public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

	public Boolean getEnabled() { return enabled; }
	public void setEnabled(Boolean enabled) { this.enabled = enabled; }

	public Integer getSortOrder() { return sortOrder; }
	public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
