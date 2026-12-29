package com.abelium.inatrace.components.integrations;

import java.util.Optional;

/**
 * Puerto para consultar productores en un sistema externo de la institución.
 *
 * <p>Este es el patrón que usamos para todo lo específico de una institución: el núcleo
 * depende de la <b>interfaz</b>, nunca de una integración concreta. La implementación que
 * se active se decide por configuración, no por una rama ni un repositorio aparte.
 *
 * <p>Siempre existe exactamente una implementación en el contexto:
 * <ul>
 *   <li>{@link NoopProducerLookup} — por defecto, no consulta nada.</li>
 *   <li>{@code CoffeeSearchProducerLookup} — solo si ANACAFÉ enciende su bandera.</li>
 * </ul>
 *
 * @see <a href="../../../../../../../../README.md">README, sección «Un backend, varias instituciones»</a>
 */
public interface ProducerLookup {

	/**
	 * Busca un productor por su código en el sistema externo. Las parcelas no vienen de acá:
	 * las tiene el GIS ({@link PlotGeometryProvider}), con el mismo código.
	 *
	 * @param affiliateCode código del productor en la institución
	 * @return el productor, o vacío si no existe o si no hay integración activa
	 * @throws ExternalSourceException si el sistema externo no responde o responde mal
	 */
	Optional<ApiExternalProducer> findByAffiliateCode(String affiliateCode);

	/** Nombre de la fuente activa, para trazas y diagnóstico. */
	String sourceName();
}
