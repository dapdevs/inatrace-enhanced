package com.abelium.inatrace.components.coffeesearch;

import com.abelium.inatrace.components.integrations.ApiExternalProducer;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.ProducerLookup;
import com.abelium.inatrace.types.Gender;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.Optional;

import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.FUENTE;
import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.texto;
import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.textos;

/**
 * Productores de <b>Coffee Search</b> (ANACAFÉ), por el código de su unidad productiva.
 *
 * <p>Este bean <b>solo existe</b> si la instancia enciende {@code COFFEESEARCH_ENABLED}. En las
 * demás instituciones la clase viaja en la imagen pero Spring ni siquiera la instancia. Es la
 * razón por la que basta <b>una sola imagen</b> de backend para todas las instituciones.
 *
 * <p>No existe un código de afiliado único, así que cada unidad entra como un productor. Si
 * ANACAFÉ llega a informar un código de titular, este es el sitio donde usarlo.
 */
@Service
@ConditionalOnProperty(name = "INATrace.integrations.coffeeSearch.enabled", havingValue = "true")
public class CoffeeSearchProducerLookup implements ProducerLookup {

	private final CoffeeSearchClient cliente;

	CoffeeSearchProducerLookup(CoffeeSearchClient cliente) {
		this.cliente = cliente;
	}

	@Override
	public Optional<ApiExternalProducer> findByAffiliateCode(String affiliateCode) {

		if (affiliateCode == null || affiliateCode.isBlank()) {
			return Optional.empty();
		}
		return cliente.consultar("unidades-productivas", affiliateCode.trim()).map(CoffeeSearchProducerLookup::aProductor);
	}

	@Override
	public String sourceName() {
		return FUENTE;
	}

	private static ApiExternalProducer aProductor(JsonNode unidad) {

		JsonNode titular = unidad.path("productor");

		ApiExternalProducer p = new ApiExternalProducer();
		p.setSource(FUENTE);
		p.setAffiliateCode(texto(unidad, "codigo"));
		p.setSurname(texto(titular, "apellidos"));
		if (p.getAffiliateCode() == null || p.getSurname() == null) {
			// Un 200 sin el dato que identifica al productor no es un productor.
			throw new ExternalSourceException(FUENTE, "Coffee Search sent a production unit without code or owner", null);
		}
		p.setName(texto(titular, "nombres"));
		p.setPhone(texto(titular, "telefono"));
		p.setEmail(texto(titular, "correo"));
		// No lo informan: se completa en INATrace.
		p.setGender(Gender.N_A);
		// Coffee Search es el registro de la caficultura de Guatemala: no informa país.
		p.setCountryCode("GT");
		p.setState(texto(unidad, "departamento"));
		p.setCity(texto(unidad, "municipio"));
		p.setProductionUnitName(texto(unidad, "nombre"));
		p.setCertifications(textos(unidad, "certificaciones"));
		p.setActive("activa".equals(texto(unidad, "estado")));
		return p;
	}
}
