package com.abelium.inatrace.components.company.api;

import com.abelium.inatrace.api.ApiBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

/**
 * Producto con marca propia de un productor.
 */
@Validated
public class ApiUserCustomerProduct extends ApiBaseEntity {

	@Schema(description = "Product name as it is sold")
	@NotNull
	private String name;

	@Schema(description = "Brand it is sold under, when different from the product name")
	private String brand;

	@Schema(description = "What the product is")
	private String description;

	@Schema(description = "Presentation it is offered in, as free text")
	private String packaging;

	@Schema(description = "Picture of the product")
	private String imageUrl;

	@Schema(description = "Where to buy it, or whom to contact")
	private String purchaseUrl;

	@Schema(description = "Whether it is being offered right now")
	private Boolean available;

	@Schema(description = "Display order")
	private Integer sortOrder;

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
