package com.abelium.inatrace.components.arcgis;

import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ApiExternalPlotCoordinate;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.PlotGeometryProvider;
import tools.jackson.databind.JsonNode;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Consulta geometrías de parcelas contra un servicio <b>ArcGIS REST</b> de la institución.
 *
 * <p>Este bean <b>solo existe</b> si la instancia enciende la bandera:
 *
 * <pre>INATRACE_INTEGRATIONS_ARCGIS_ENABLED=true</pre>
 *
 * <p>Como el resto de integraciones, en las demás instituciones la clase viaja en la imagen
 * pero Spring ni siquiera la instancia. Y como el resto, <b>falla ruidosamente al arrancar</b>
 * si está encendida y mal configurada, en lugar de callar y devolver vacío.
 *
 * <p>Tres particularidades de ArcGIS que condicionan esta implementación, comprobadas contra
 * un servicio real:
 *
 * <ol>
 *   <li><b>Los errores llegan con HTTP 200.</b> Ante una consulta inválida el servicio
 *       responde 200 con un objeto {@code error} en el cuerpo. Mirar solo el código de
 *       estado haría que un fallo de configuración se viera como «este productor no tiene
 *       parcelas», que es la peor forma de fallar.</li>
 *   <li><b>Los vértices vienen como [longitud, latitud]</b>, en ese orden.</li>
 *   <li><b>La geometría puede traer varios anillos</b>: el primero es el contorno exterior
 *       y los siguientes son agujeros. El modelo de parcela de INATrace es un contorno
 *       único, así que se conserva el primero.</li>
 * </ol>
 */
@Service
@ConditionalOnProperty(name = "INATrace.integrations.arcgis.enabled", havingValue = "true")
public class ArcGisPlotGeometryProvider implements PlotGeometryProvider {

	private static final Logger logger = LoggerFactory.getLogger(ArcGisPlotGeometryProvider.class);

	private static final Duration TIMEOUT = Duration.ofSeconds(20);

	@Value("${INATrace.integrations.arcgis.baseURL:}")
	private String baseURL;

	/** Índice de la capa dentro del servicio. */
	@Value("${INATrace.integrations.arcgis.layerId:0}")
	private String layerId;

	/** Token de ArcGIS Enterprise, si el servicio lo exige. */
	@Value("${INATrace.integrations.arcgis.token:}")
	private String token;

	/** Campo de la capa que guarda el código del productor. */
	@Value("${INATrace.integrations.arcgis.producerCodeField:}")
	private String producerCodeField;

	/** Campo que identifica la parcela. Por defecto, el identificador propio de ArcGIS. */
	@Value("${INATrace.integrations.arcgis.plotIdField:OBJECTID}")
	private String plotIdField;

	/** Campo con el nombre legible de la parcela. Opcional. */
	@Value("${INATrace.integrations.arcgis.plotNameField:}")
	private String plotNameField;

	@PostConstruct
	void validarConfiguracion() {

		if (baseURL == null || baseURL.isBlank()) {
			throw new IllegalStateException(
					"La integración con ArcGIS está encendida pero falta "
							+ "INATrace.integrations.arcgis.baseURL. Configurala o apagá "
							+ "INATRACE_INTEGRATIONS_ARCGIS_ENABLED.");
		}

		if (producerCodeField == null || producerCodeField.isBlank()) {
			throw new IllegalStateException(
					"La integración con ArcGIS está encendida pero falta "
							+ "INATrace.integrations.arcgis.producerCodeField: sin saber qué campo "
							+ "de la capa guarda el código del productor no se puede consultar nada.");
		}

		logger.info("Integración ArcGIS activa: {} (capa {})", baseURL, layerId);
	}

	@Override
	public List<ApiExternalPlot> findPlotsByProducer(String producerCode) {

		if (producerCode == null || producerCode.isBlank()) {
			return Collections.emptyList();
		}

		return consultar(producerCodeField + " = '" + escaparLiteral(producerCode) + "'");
	}

	@Override
	public Optional<ApiExternalPlot> findPlotByExternalId(String externalId) {

		if (externalId == null || externalId.isBlank()) {
			return Optional.empty();
		}

		return consultar(plotIdField + " = '" + escaparLiteral(externalId) + "'").stream().findFirst();
	}

	/**
	 * En SQL, y ArcGIS acepta un subconjunto de SQL en la cláusula {@code where}, la comilla
	 * simple se escapa duplicándola. Sin esto, un código con apóstrofo rompería la consulta
	 * o permitiría inyectar condiciones.
	 */
	private String escaparLiteral(String valor) {
		return valor.replace("'", "''");
	}

	private List<ApiExternalPlot> consultar(String where) {

		String uri = UriComponentsBuilder.fromUriString(baseURL.replaceAll("/+$", ""))
				.pathSegment(layerId, "query")
				.queryParam("where", where)
				.queryParam("outFields", "*")
				.queryParam("returnGeometry", "true")
				.queryParam("outSR", "4326")
				.queryParam("f", "json")
				.queryParamIfPresent("token", Optional.ofNullable(
						token == null || token.isBlank() ? null : token))
				.build()
				.encode()
				.toUriString();

		JsonNode respuesta;

		try {
			// Se pasa un URI ya construido y no una cadena: WebClient trata la cadena como
			// plantilla y la vuelve a codificar, de modo que un %20 acabaría como %2520 y el
			// servicio no encontraría nada. Costó un test en vivo descubrirlo.
			respuesta = WebClient.create()
					.get()
					.uri(URI.create(uri))
					.accept(MediaType.APPLICATION_JSON)
					.retrieve()
					.bodyToMono(JsonNode.class)
					.block(TIMEOUT);
		} catch (Exception e) {
			logger.error("No se pudo consultar ArcGIS ({}): {}", baseURL, e.getMessage());
			throw new ExternalSourceException(sourceName(), "The GIS is not available", e);
		}

		if (respuesta == null) {
			throw new ExternalSourceException(sourceName(), "The GIS sent an empty response", null);
		}

		// ArcGIS informa los errores dentro de una respuesta 200. Si no se mira acá, un
		// fallo de configuración se confunde con «no hay parcelas».
		JsonNode error = respuesta.get("error");
		if (error != null) {
			logger.error("ArcGIS devolvió un error para la consulta [{}]: código {} — {}",
					where,
					error.path("code").asString("?"),
					error.path("message").asString("sin mensaje"));
			throw new ExternalSourceException(sourceName(), "The GIS rejected the query", null);
		}

		return mapearParcelas(respuesta);
	}

	// Visible para pruebas: el mapeo es la parte que más conviene tener cubierta.
	List<ApiExternalPlot> mapearParcelas(JsonNode respuesta) {

		List<ApiExternalPlot> parcelas = new ArrayList<>();
		JsonNode features = respuesta.path("features");

		if (!features.isArray()) {
			return parcelas;
		}

		for (JsonNode feature : features) {

			ApiExternalPlot parcela = new ApiExternalPlot();
			parcela.setSource(sourceName());

			JsonNode atributos = feature.path("attributes");
			parcela.setExternalId(textoDe(atributos, plotIdField));
			parcela.setProducerCode(textoDe(atributos, producerCodeField));

			if (plotNameField != null && !plotNameField.isBlank()) {
				parcela.setName(textoDe(atributos, plotNameField));
			}

			parcela.setCoordinates(mapearContorno(feature.path("geometry")));
			parcelas.add(parcela);
		}

		return parcelas;
	}

	/**
	 * Traduce el contorno exterior a coordenadas. Se descartan los anillos siguientes, que
	 * en ArcGIS representan agujeros.
	 */
	private List<ApiExternalPlotCoordinate> mapearContorno(JsonNode geometria) {

		List<ApiExternalPlotCoordinate> coordenadas = new ArrayList<>();
		JsonNode anillos = geometria.path("rings");

		if (!anillos.isArray() || anillos.isEmpty()) {
			return coordenadas;
		}

		for (JsonNode vertice : anillos.get(0)) {
			// Cada vértice es [longitud, latitud], en ese orden.
			if (vertice.isArray() && vertice.size() >= 2) {
				coordenadas.add(new ApiExternalPlotCoordinate(
						vertice.get(1).asDouble(),
						vertice.get(0).asDouble()));
			}
		}

		return coordenadas;
	}

	private String textoDe(JsonNode atributos, String campo) {
		if (campo == null || campo.isBlank()) {
			return null;
		}
		JsonNode valor = atributos.path(campo);
		return valor.isMissingNode() || valor.isNull() ? null : valor.asString();
	}

	@Override
	public String sourceName() {
		return "arcgis";
	}
}
