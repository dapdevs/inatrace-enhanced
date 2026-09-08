package com.abelium.inatrace.components.stockorder.api;

import com.abelium.inatrace.api.ApiBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;

/**
 * Parcela de origen de un lote, en su forma mínima.
 *
 * <p>Deliberadamente ligera: un lote solo necesita decir de qué parcelas viene y con qué
 * GeoID. Las geometrías completas se consultan desde el productor, y meterlas acá inflaría
 * cada listado de existencias sin que nadie las use.</p>
 */
@Validated
public class ApiStockOrderPlot extends ApiBaseEntity {

	@Schema(description = "Name of the plot")
	private String plotName;

	@Schema(description = "Geo-ID of the plot, when it has one")
	private String geoId;

	@Schema(description = "Identifier of the plot in the institution's geospatial system, when it came from there")
	private String externalId;

	public String getPlotName() {
		return plotName;
	}

	public void setPlotName(String plotName) {
		this.plotName = plotName;
	}

	public String getGeoId() {
		return geoId;
	}

	public void setGeoId(String geoId) {
		this.geoId = geoId;
	}

	public String getExternalId() {
		return externalId;
	}

	public void setExternalId(String externalId) {
		this.externalId = externalId;
	}
}
