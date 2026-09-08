package com.abelium.inatrace.components.integrations;

import java.util.ArrayList;
import java.util.List;

/**
 * Parcela tal como la devuelve un sistema geoespacial externo, antes de asociarla a una
 * parcela de INATrace.
 */
public class ApiExternalPlot {

	private String externalId;
	private String name;
	private String producerCode;
	private String source;

	/**
	 * Contorno exterior de la parcela. Los agujeros interiores, si el servicio los
	 * devuelve, se descartan: el modelo de parcela de INATrace es un único contorno.
	 */
	private List<ApiExternalPlotCoordinate> coordinates = new ArrayList<>();

	public String getExternalId() { return externalId; }
	public void setExternalId(String externalId) { this.externalId = externalId; }

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public String getProducerCode() { return producerCode; }
	public void setProducerCode(String producerCode) { this.producerCode = producerCode; }

	public String getSource() { return source; }
	public void setSource(String source) { this.source = source; }

	public List<ApiExternalPlotCoordinate> getCoordinates() { return coordinates; }
	public void setCoordinates(List<ApiExternalPlotCoordinate> coordinates) { this.coordinates = coordinates; }
}
