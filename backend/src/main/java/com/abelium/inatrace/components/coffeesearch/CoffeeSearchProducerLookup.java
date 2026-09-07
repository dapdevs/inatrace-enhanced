package com.abelium.inatrace.components.coffeesearch;

import com.abelium.inatrace.components.integrations.ApiExternalProducer;
import com.abelium.inatrace.components.integrations.ProducerLookup;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Consulta de productores contra <b>Coffee Search</b> (ANACAFÉ), por código de afiliado.
 *
 * <p>Este bean <b>solo existe</b> si la instancia enciende la bandera:
 *
 * <pre>INATRACE_INTEGRATIONS_COFFEESEARCH_ENABLED=true</pre>
 *
 * <p>En las demás instituciones la clase viaja en la imagen pero Spring ni siquiera la
 * instancia, así que no cuesta nada. Es la razón por la que basta <b>una sola imagen</b> de
 * backend para todas las instituciones.
 *
 * <p><b>Falla ruidosamente a propósito:</b> si la integración está encendida pero mal
 * configurada, la aplicación no arranca. Preferimos eso a la alternativa —quedarse en
 * silencio devolviendo vacío—, que es justo el problema documentado como hallazgo H6 en
 * la integración de AgStack.
 */
@Service
@ConditionalOnProperty(name = "INATrace.integrations.coffeeSearch.enabled", havingValue = "true")
public class CoffeeSearchProducerLookup implements ProducerLookup {

	private static final Logger logger = LoggerFactory.getLogger(CoffeeSearchProducerLookup.class);

	@Value("${INATrace.integrations.coffeeSearch.baseURL:}")
	private String baseURL;

	@Value("${INATrace.integrations.coffeeSearch.apiKey:}")
	private String apiKey;

	@PostConstruct
	void validarConfiguracion() {
		if (baseURL == null || baseURL.isBlank()) {
			throw new IllegalStateException(
					"La integración con Coffee Search está encendida pero falta "
							+ "INATrace.integrations.coffeeSearch.baseURL. Configurala o apagá "
							+ "INATRACE_INTEGRATIONS_COFFEESEARCH_ENABLED.");
		}
		logger.info("Integración Coffee Search activa: {}", baseURL);
	}

	@Override
	public Optional<ApiExternalProducer> findByAffiliateCode(String affiliateCode) {
		if (affiliateCode == null || affiliateCode.isBlank()) {
			return Optional.empty();
		}
		// TODO(ANACAFÉ): implementar la llamada real cuando se confirmen el endpoint,
		// la autenticación y el formato del código de afiliado.
		// Ver el Excel «Consultas a ANACAFÉ», preguntas 15 a 17.
		throw new UnsupportedOperationException(
				"La consulta a Coffee Search todavía no está implementada: falta la "
						+ "documentación de su API. Ver «Consultas a ANACAFÉ».");
	}

	@Override
	public String sourceName() {
		return "coffee-search";
	}
}
