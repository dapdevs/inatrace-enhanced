package com.abelium.inatrace.components.integrations;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/** Implementación por defecto: la instancia no tiene un sistema externo de lotes. */
@Service
@ConditionalOnProperty(
		name = "INATrace.integrations.coffeeSearch.enabled",
		havingValue = "false",
		matchIfMissing = true)
public class NoopLotLookup implements LotLookup {

	@Override
	public List<ApiExternalLot> findAvailableByProducer(String producerCode) {
		return List.of();
	}

	@Override
	public Optional<ApiExternalLot> findByCode(String lotCode) {
		return Optional.empty();
	}

	@Override
	public String sourceName() {
		return "none";
	}
}
