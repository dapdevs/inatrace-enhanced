package com.abelium.inatrace.components.coffeesearch;

import com.abelium.inatrace.components.integrations.ExternalSourceException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Consultas HTTP a <b>Coffee Search</b> (ANACAFÉ). Solo existe si la instancia enciende la
 * bandera {@code COFFEESEARCH_ENABLED}.
 *
 * <p>Sigue la <b>propuesta de APIs v0.2</b> (19.12.2026), que ANACAFÉ todavía no confirmó. Si su
 * servicio usa otras rutas, nombres o autenticación, el cambio queda dentro de este paquete.
 *
 * <p><b>Falla ruidosamente a propósito:</b> encendida sin configurar, la aplicación no arranca;
 * y si el servicio no responde se informa, en vez de decir que no hay datos.
 */
@Component
@ConditionalOnProperty(name = "INATrace.integrations.coffeeSearch.enabled", havingValue = "true")
public class CoffeeSearchClient {

	static final String FUENTE = "coffee-search";

	private static final Logger logger = LoggerFactory.getLogger(CoffeeSearchClient.class);
	private static final Duration TIMEOUT = Duration.ofSeconds(20);
	/** Una lista de lotes puede pasar los 256 KB que WebClient acepta por defecto. */
	private static final int TAMANO_MAXIMO = 4 * 1024 * 1024;

	@Value("${INATrace.integrations.coffeeSearch.baseURL:}")
	private String baseURL;

	@Value("${INATrace.integrations.coffeeSearch.apiKey:}")
	private String apiKey;

	@PostConstruct
	void validarConfiguracion() {
		if (baseURL == null || baseURL.isBlank()) {
			throw new IllegalStateException(
					"La integración con Coffee Search está encendida pero falta "
							+ "INATrace.integrations.coffeeSearch.baseURL. Configurala o apagá "
							+ "COFFEESEARCH_ENABLED.");
		}
		logger.info("Integración Coffee Search activa: {}", baseURL);
	}

	Optional<JsonNode> consultar(String... ruta) {
		return consultar(Map.of(), ruta);
	}

	/** Vacío solo si el servicio responde 404. Cualquier otra falla es una excepción. */
	Optional<JsonNode> consultar(Map<String, String> parametros, String... ruta) {

		// Todo va como variable: así un código no puede cambiar la ruta ni los parámetros.
		UriComponentsBuilder uri = UriComponentsBuilder.fromUriString(baseURL.replaceAll("/+$", ""));
		Map<String, Object> valores = new HashMap<>(parametros);
		for (int i = 0; i < ruta.length; i++) {
			uri.pathSegment("{ruta" + i + "}");
			valores.put("ruta" + i, ruta[i]);
		}
		// Ordenados: Map.of cambia de orden en cada arranque, y la misma consulta debe pedir la misma dirección.
		new TreeMap<>(parametros).keySet().forEach(nombre -> uri.queryParam(nombre, "{" + nombre + "}"));
		URI destino = uri.encode().buildAndExpand(valores).toUri();

		JsonNode cuerpo;
		try {
			cuerpo = WebClient.builder()
					.codecs(c -> c.defaultCodecs().maxInMemorySize(TAMANO_MAXIMO))
					.build()
					.get()
					.uri(destino)
					.accept(MediaType.APPLICATION_JSON)
					.headers(h -> {
						if (apiKey != null && !apiKey.isBlank()) {
							h.set("X-API-Key", apiKey);
						}
					})
					.retrieve()
					.bodyToMono(JsonNode.class)
					.block(TIMEOUT);
		} catch (WebClientResponseException.NotFound e) {
			return Optional.empty();
		} catch (WebClientResponseException e) {
			logger.error("Coffee Search respondió {} ({})", e.getStatusCode().value(), baseURL);
			throw new ExternalSourceException(FUENTE, "Coffee Search responded " + e.getStatusCode().value(), e);
		} catch (RuntimeException e) {
			logger.error("No se pudo consultar Coffee Search ({}): {}", baseURL, e.getMessage());
			throw new ExternalSourceException(FUENTE, "Coffee Search is not available", e);
		}

		if (cuerpo == null) {
			throw new ExternalSourceException(FUENTE, "Coffee Search sent an empty response", null);
		}
		return Optional.of(cuerpo);
	}

	static String texto(JsonNode n, String campo) {
		JsonNode v = n.path(campo);
		if (v.isMissingNode() || v.isNull()) {
			return null;
		}
		String s = v.asString("").trim();
		return s.isEmpty() ? null : s;
	}

	static List<String> textos(JsonNode n, String campo) {
		return n.path(campo).valueStream().map(v -> v.asString("").trim()).filter(s -> !s.isEmpty()).toList();
	}

	static BigDecimal numero(JsonNode n, String campo) {
		return n.path(campo).isNumber() ? n.path(campo).decimalValue() : null;
	}

	static LocalDate fecha(JsonNode n, String campo) {
		String s = texto(n, campo);
		try {
			return s == null ? null : LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
		} catch (DateTimeParseException e) {
			return null;
		}
	}
}
