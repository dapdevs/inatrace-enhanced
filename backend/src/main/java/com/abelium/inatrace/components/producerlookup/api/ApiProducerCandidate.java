package com.abelium.inatrace.components.producerlookup.api;

import com.abelium.inatrace.components.company.api.ApiPlot;
import com.abelium.inatrace.types.Gender;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.List;

/**
 * Productor de la institución listo para revisarse en la ficha. No está guardado en INATrace:
 * se incorpora por el camino habitual, igual que las parcelas del GIS.
 */
public class ApiProducerCandidate {

	@Schema(description = "Producer code in the institution; becomes the company internal ID")
	private String affiliateCode;

	@Schema(description = "Given names")
	private String name;

	@Schema(description = "Surnames or legal name")
	private String surname;

	@Schema(description = "Gender")
	private Gender gender;

	@Schema(description = "Country code (ISO 3166-1 alpha-2)")
	private String countryCode;

	@Schema(description = "State, province or region")
	private String state;

	@Schema(description = "City or town")
	private String city;

	@Schema(description = "Street address or reference")
	private String address;

	@Schema(description = "Phone number")
	private String phone;

	@Schema(description = "Email")
	private String email;

	@Schema(description = "False when the institution has the producer inactive: do not add")
	private Boolean active;

	@Schema(description = "Name of the farm or production unit")
	private String productionUnitName;

	@Schema(description = "Certifications declared in the institution, by name")
	private List<String> certifications = new ArrayList<>();

	@Schema(description = "Plots found in the institution's GIS, without ID")
	private List<ApiPlot> plots = new ArrayList<>();

	@Schema(description = "True when the GIS did not answer, so the plots are missing")
	private Boolean plotsUnavailable = false;

	@Schema(description = "ID of the producer already registered with this code in the company, if any")
	private Long userCustomerId;

	public String getAffiliateCode() { return affiliateCode; }
	public void setAffiliateCode(String affiliateCode) { this.affiliateCode = affiliateCode; }

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public String getSurname() { return surname; }
	public void setSurname(String surname) { this.surname = surname; }

	public Gender getGender() { return gender; }
	public void setGender(Gender gender) { this.gender = gender; }

	public String getCountryCode() { return countryCode; }
	public void setCountryCode(String countryCode) { this.countryCode = countryCode; }

	public String getState() { return state; }
	public void setState(String state) { this.state = state; }

	public String getCity() { return city; }
	public void setCity(String city) { this.city = city; }

	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }

	public String getPhone() { return phone; }
	public void setPhone(String phone) { this.phone = phone; }

	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }

	public Boolean getActive() { return active; }
	public void setActive(Boolean active) { this.active = active; }

	public List<ApiPlot> getPlots() { return plots; }
	public void setPlots(List<ApiPlot> plots) { this.plots = plots; }

	public String getProductionUnitName() { return productionUnitName; }
	public void setProductionUnitName(String productionUnitName) { this.productionUnitName = productionUnitName; }

	public List<String> getCertifications() { return certifications; }
	public void setCertifications(List<String> certifications) { this.certifications = certifications; }

	public Boolean getPlotsUnavailable() { return plotsUnavailable; }
	public void setPlotsUnavailable(Boolean plotsUnavailable) { this.plotsUnavailable = plotsUnavailable; }

	public Long getUserCustomerId() { return userCustomerId; }
	public void setUserCustomerId(Long userCustomerId) { this.userCustomerId = userCustomerId; }
}
