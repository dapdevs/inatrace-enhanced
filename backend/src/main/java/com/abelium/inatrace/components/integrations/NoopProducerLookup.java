package com.abelium.inatrace.components.integrations;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Implementación por defecto: no consulta ningún sistema externo.
 *
 * <p>Es la que corre en toda instancia que no encienda una integración concreta. Devolver
 * vacío es una respuesta legítima, no un error: la instancia simplemente no tiene un sistema
 * externo de productores.
 */
@Service
@ConditionalOnProperty(
		name = "INATrace.integrations.coffeeSearch.enabled",
		havingValue = "false",
		matchIfMissing = true)
public class NoopProducerLookup implements ProducerLookup {

	@Override
	public Optional<ApiExternalProducer> findByAffiliateCode(String affiliateCode) {
		return Optional.empty();
	}

	@Override
	public String sourceName() {
		return "none";
	}
}
