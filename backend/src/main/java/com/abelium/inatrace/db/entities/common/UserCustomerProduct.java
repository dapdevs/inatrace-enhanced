package com.abelium.inatrace.db.entities.common;

import com.abelium.inatrace.db.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;

/**
 * Producto con marca propia de un productor.
 *
 * <p>Hasta ahora el producto final colgaba de la empresa, de modo que un productor que tuesta
 * y vende su propio café no tenía dónde registrarlo. Este es su apartado.</p>
 *
 * <p>Los campos son <b>deliberadamente genéricos</b>: la plataforma no es solo de café, y un
 * productor de cacao con su propia marca de chocolate tiene el mismo problema. Nada acá
 * menciona tueste ni grano.</p>
 */
@Entity
public class UserCustomerProduct extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY)
	private UserCustomer userCustomer;

	/** Nombre del producto tal como se vende. */
	@Column(nullable = false)
	private String name;

	/** Marca bajo la que se vende, cuando difiere del nombre del producto. */
	@Column
	private String brand;

	@Column(columnDefinition = "TEXT")
	private String description;

	/**
	 * Presentación en que se ofrece, en texto libre: es descripción comercial, no una
	 * categoría sobre la que haya que filtrar.
	 */
	@Column
	private String packaging;

	/** Fotografía del producto, para mostrarlo en su perfil. */
	@Column(columnDefinition = "TEXT")
	private String imageUrl;

	/** Dónde comprarlo o a quién escribir. */
	@Column(columnDefinition = "TEXT")
	private String purchaseUrl;

	/** Si se está ofreciendo ahora mismo. */
	@Column
	private Boolean available;

	@Column
	private Integer sortOrder;

	public UserCustomer getUserCustomer() { return userCustomer; }
	public void setUserCustomer(UserCustomer userCustomer) { this.userCustomer = userCustomer; }

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public String getBrand() { return brand; }
	public void setBrand(String brand) { this.brand = brand; }

	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }

	public String getPackaging() { return packaging; }
	public void setPackaging(String packaging) { this.packaging = packaging; }

	public String getImageUrl() { return imageUrl; }
	public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

	public String getPurchaseUrl() { return purchaseUrl; }
	public void setPurchaseUrl(String purchaseUrl) { this.purchaseUrl = purchaseUrl; }

	public Boolean getAvailable() { return available; }
	public void setAvailable(Boolean available) { this.available = available; }

	public Integer getSortOrder() { return sortOrder; }
	public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
