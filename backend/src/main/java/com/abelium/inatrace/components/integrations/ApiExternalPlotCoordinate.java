package com.abelium.inatrace.components.integrations;

/**
 * Un vértice de la geometría de una parcela externa, en grados decimales (EPSG:4326).
 *
 * <p>Deliberadamente independiente del modelo de INATrace: cada integración traduce su
 * propia respuesta a esta forma neutra, y la conversión al modelo interno ocurre en un
 * único sitio.
 */
public class ApiExternalPlotCoordinate {

	private Double latitude;
	private Double longitude;

	public ApiExternalPlotCoordinate() {
	}

	public ApiExternalPlotCoordinate(Double latitude, Double longitude) {
		this.latitude = latitude;
		this.longitude = longitude;
	}

	public Double getLatitude() { return latitude; }
	public void setLatitude(Double latitude) { this.latitude = latitude; }

	public Double getLongitude() { return longitude; }
	public void setLongitude(Double longitude) { this.longitude = longitude; }
}
