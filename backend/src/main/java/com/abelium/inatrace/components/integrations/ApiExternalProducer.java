package com.abelium.inatrace.components.integrations;

import com.abelium.inatrace.types.Gender;

import java.util.ArrayList;
import java.util.List;

/**
 * Productor tal como lo devuelve un sistema externo, antes de mapearlo al modelo de INATrace.
 * Solo lleva lo que INATrace usa: cada integración traduce su propia respuesta a esto.
 */
public class ApiExternalProducer {

	/**
	 * Identifica al productor en los dos sistemas. En ANACAFÉ es el código de su unidad
	 * productiva, porque no existe un código de afiliado único.
	 */
	private String affiliateCode;
	private String name;
	/** Apellidos o, si es persona jurídica, la razón social. */
	private String surname;
	private Gender gender;
	/** País (ISO 3166-1 alfa-2). */
	private String countryCode;
	/** Departamento, estado o región. */
	private String state;
	/** Municipio o ciudad. */
	private String city;
	private String address;
	private String phone;
	private String email;
	/** Falso si la institución lo tiene dado de baja: no se incorpora. */
	private Boolean active;
	/** Nombre de la finca o unidad productiva. */
	private String productionUnitName;
	/** Certificaciones que declara, con el nombre que usa la institución. */
	private List<String> certifications = new ArrayList<>();
	private String source;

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

	public String getProductionUnitName() { return productionUnitName; }
	public void setProductionUnitName(String productionUnitName) { this.productionUnitName = productionUnitName; }

	public List<String> getCertifications() { return certifications; }
	public void setCertifications(List<String> certifications) { this.certifications = certifications; }

	public String getSource() { return source; }
	public void setSource(String source) { this.source = source; }
}
