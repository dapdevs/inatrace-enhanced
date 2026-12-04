package com.abelium.inatrace.components.integrations;

import java.util.List;
import java.util.Optional;

/**
 * Puerto para obtener geometrías de parcelas desde el sistema geoespacial de la institución.
 *
 * <p>Mismo patrón que {@link ProducerLookup}: el núcleo depende de la <b>interfaz</b> y la
 * implementación activa se decide por configuración. Siempre existe exactamente una en el
 * contexto:
 *
 * <ul>
 *   <li>{@link NoopPlotGeometryProvider} — por defecto, no consulta nada.</li>
 *   <li>{@code ArcGisPlotGeometryProvider} — solo si la instancia enciende su bandera.</li>
 * </ul>
 *
 * @see <a href="../../../../../../../../README.md">README, sección «Un backend, varias instituciones»</a>
 */
public interface PlotGeometryProvider {

	/**
	 * Parcelas asociadas a un productor en el sistema externo.
	 *
	 * @param producerCode identificador del productor en ese sistema
	 * @return las parcelas encontradas, o lista vacía si no hay ninguna o no hay integración activa
	 * @throws ExternalSourceException si el sistema externo no responde o responde mal
	 */
	List<ApiExternalPlot> findPlotsByProducer(String producerCode);

	/**
	 * Una parcela concreta por su identificador en el sistema externo.
	 */
	Optional<ApiExternalPlot> findPlotByExternalId(String externalId);

	/** Nombre de la fuente activa, para trazas y diagnóstico. */
	String sourceName();
}
