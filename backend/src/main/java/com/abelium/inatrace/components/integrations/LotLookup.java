package com.abelium.inatrace.components.integrations;

import java.util.List;
import java.util.Optional;

/**
 * Puerto para consultar los lotes de café del sistema de la institución. Mismo patrón que
 * {@link ProducerLookup}: siempre hay exactamente una implementación en el contexto, y cuál es
 * se decide por configuración. Solo lee.
 */
public interface LotLookup {

	/**
	 * Lotes que la institución ofrece como disponibles para un productor.
	 *
	 * @throws ExternalSourceException si el sistema externo no responde o responde mal
	 */
	List<ApiExternalLot> findAvailableByProducer(String producerCode);

	/**
	 * Un lote por su código, en el estado que tenga.
	 *
	 * @throws ExternalSourceException si el sistema externo no responde o responde mal
	 */
	Optional<ApiExternalLot> findByCode(String lotCode);

	/** Nombre de la fuente activa, para trazas y diagnóstico. */
	String sourceName();
}
