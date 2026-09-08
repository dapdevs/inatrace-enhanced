package com.abelium.inatrace.components.integrations;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Implementación por defecto: no consulta ningún sistema geoespacial externo.
 *
 * <p>Devolver vacío es una respuesta legítima, no un error: la instancia simplemente no
 * tiene un GIS institucional conectado.
 */
@Service
@ConditionalOnProperty(
		name = "INATrace.integrations.arcgis.enabled",
		havingValue = "false",
		matchIfMissing = true)
public class NoopPlotGeometryProvider implements PlotGeometryProvider {

	@Override
	public List<ApiExternalPlot> findPlotsByProducer(String producerCode) {
		return Collections.emptyList();
	}

	@Override
	public Optional<ApiExternalPlot> findPlotByExternalId(String externalId) {
		return Optional.empty();
	}

	@Override
	public String sourceName() {
		return "none";
	}
}
