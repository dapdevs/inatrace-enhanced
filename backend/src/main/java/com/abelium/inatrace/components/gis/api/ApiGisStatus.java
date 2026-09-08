package com.abelium.inatrace.components.gis.api;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Estado de la integración geoespacial de la instancia.
 *
 * <p>Permite que la interfaz no ofrezca importar desde el GIS en instituciones que no
 * tienen uno conectado, en vez de mostrar un botón que siempre falla.
 */
public class ApiGisStatus {

	@Schema(description = "Whether a geospatial integration is active in this instance")
	private Boolean enabled;

	@Schema(description = "Name of the active source, for diagnostics")
	private String source;

	public ApiGisStatus() {
	}

	public ApiGisStatus(Boolean enabled, String source) {
		this.enabled = enabled;
		this.source = source;
	}

	public Boolean getEnabled() { return enabled; }
	public void setEnabled(Boolean enabled) { this.enabled = enabled; }

	public String getSource() { return source; }
	public void setSource(String source) { this.source = source; }
}
