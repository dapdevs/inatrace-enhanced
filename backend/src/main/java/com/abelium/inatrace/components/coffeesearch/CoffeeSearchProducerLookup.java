package com.abelium.inatrace.components.coffeesearch;

import com.abelium.inatrace.components.integrations.ApiExternalPlot;
import com.abelium.inatrace.components.integrations.ApiExternalPlotCoordinate;
import com.abelium.inatrace.components.integrations.ApiExternalProducer;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.ProducerLookup;
import com.abelium.inatrace.types.Gender;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Consulta de productores contra <b>Coffee Search</b> (ANACAFÉ), por código de afiliado.
 *
 * <p>Este bean <b>solo existe</b> si la instancia enciende la bandera:
 *
 * <pre>COFFEESEARCH_ENABLED=true</pre>
 *
 * <p>En las demás instituciones la clase viaja en la imagen pero Spring ni siquiera la
 * instancia, así que no cuesta nada. Es la razón por la que basta <b>una sola imagen</b> de
 * backend para todas las instituciones.
 *
 * <p>Sigue la <b>propuesta de APIs v0.1</b> (03.12.2026), que ANACAFÉ todavía no confirmó.
 * Solo lee. Si su servicio usa otras rutas, nombres o autenticación, este es el único
 * archivo que cambia: el resto del sistema trabaja con {@link ApiExternalProducer}.
 *
 * <p><b>Falla ruidosamente a propósito:</b> encendida sin configurar, la aplicación no
 * arranca; y si el servicio no responde se informa, en vez de decir que el productor no existe.
 */
@Service
@ConditionalOnProperty(name = "INATrace.integrations.coffeeSearch.enabled", havingValue = "true")
public class CoffeeSearchProducerLookup implements ProducerLookup {

	private static final Logger logger = LoggerFactory.getLogger(CoffeeSearchProducerLookup.class);

	private static final String FUENTE = "coffee-search";
	private static final Duration TIMEOUT = Duration.ofSeconds(20);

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

	@Override
	public Optional<ApiExternalProducer> findByAffiliateCode(String affiliateCode) {

		if (affiliateCode == null || affiliateCode.isBlank()) {
			return Optional.empty();
		}
		String codigo = affiliateCode.trim();

		Optional<JsonNode> respuesta = consultar("productores", codigo);
		if (respuesta.isEmpty()) {
			return Optional.empty();
		}

		ApiExternalProducer productor = aProductor(respuesta.get());
		// Un productor dado de baja no se incorpora: no hace falta pedir sus unidades.
		if (Boolean.TRUE.equals(productor.getActive())) {
			consultar("productores", codigo, "unidades-productivas")
					.ifPresent(unidades -> productor.setPlots(aParcelas(unidades)));
		}
		return Optional.of(productor);
	}

	@Override
	public String sourceName() {
		return FUENTE;
	}

	/** Vacío solo si el servicio responde 404. Cualquier otra falla es una excepción. */
	private Optional<JsonNode> consultar(String... ruta) {

		String uri = UriComponentsBuilder.fromUriString(baseURL.replaceAll("/+$", ""))
				.pathSegment(ruta)
				.build()
				.encode()
				.toUriString();

		JsonNode cuerpo;
		try {
			cuerpo = WebClient.create()
					.get()
					// URI ya armado: como cadena, WebClient lo volvería a codificar.
					.uri(URI.create(uri))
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

	private ApiExternalProducer aProductor(JsonNode n) {

		ApiExternalProducer p = new ApiExternalProducer();
		p.setSource(FUENTE);
		p.setAffiliateCode(texto(n, "codigoAfiliado"));
		if (p.getAffiliateCode() == null) {
			// Un 200 sin el dato que identifica al productor no es un productor.
			throw new ExternalSourceException(FUENTE, "Coffee Search sent a producer without code", null);
		}
		p.setName(texto(n, "nombres"));
		p.setSurname(texto(n, "apellidos"));
		p.setGender(aGenero(texto(n, "genero")));
		// Coffee Search es el registro de la caficultura de Guatemala: no informa país.
		p.setCountryCode("GT");
		p.setState(texto(n, "departamento"));
		p.setCity(texto(n, "municipio"));
		p.setAddress(texto(n, "direccion"));
		p.setPhone(texto(n, "telefono"));
		p.setEmail(texto(n, "correo"));
		p.setActive("activo".equals(texto(n, "estado")));
		return p;
	}

	private static Gender aGenero(String valor) {
		return switch (valor == null ? "" : valor) {
			case "F" -> Gender.FEMALE;
			case "M" -> Gender.MALE;
			case "otro" -> Gender.DIVERSE;
			default -> Gender.N_A;
		};
	}

	/** Una parcela por cada polígono o punto de las unidades formalizadas. */
	private List<ApiExternalPlot> aParcelas(JsonNode unidades) {

		List<ApiExternalPlot> parcelas = new ArrayList<>();

		for (JsonNode unidad : unidades) {
			if (!"formalizada".equals(texto(unidad, "estado"))) {
				continue;
			}
			JsonNode terrenos = unidad.path("parcelas");
			String nombre = texto(unidad, "nombre");
			boolean unica = terrenos.size() == 1;

			int i = 0;
			for (JsonNode terreno : terrenos) {
				i++;
				ApiExternalPlot parcela = new ApiExternalPlot();
				parcela.setSource(FUENTE);
				parcela.setExternalId(texto(terreno, "codigo"));
				parcela.setProducerCode(texto(unidad, "codigoAfiliado"));
				parcela.setName(unica || nombre == null ? nombre : nombre + " " + i);
				parcela.setSizeHa(terreno.path("areaHa").isNumber() ? terreno.path("areaHa").asDouble() : null);
				// Las plantas se informan por unidad: con varios terrenos no se sabe cómo repartirlas.
				if (unica && unidad.path("numeroPlantas").isNumber()) {
					parcela.setNumberOfPlants(unidad.path("numeroPlantas").asInt());
				}
				parcela.setOrganicSince(fecha(unidad, "organicaDesde"));
				parcela.setCoordinates(aCoordenadas(terreno.path("geometria")));
				parcelas.add(parcela);
			}
		}
		return parcelas;
	}

	/** GeoJSON {@code Polygon} (contorno exterior) o {@code Point}: pares [longitud, latitud]. */
	private static List<ApiExternalPlotCoordinate> aCoordenadas(JsonNode geometria) {

		List<ApiExternalPlotCoordinate> puntos = new ArrayList<>();
		JsonNode coordenadas = geometria.path("coordinates");

		switch (geometria.path("type").asString("")) {
			case "Polygon" -> coordenadas.path(0).forEach(v -> agregar(puntos, v));
			case "Point" -> agregar(puntos, coordenadas);
			default -> { }
		}
		return puntos;
	}

	private static void agregar(List<ApiExternalPlotCoordinate> puntos, JsonNode v) {
		if (v.path(0).isNumber() && v.path(1).isNumber()) {
			puntos.add(new ApiExternalPlotCoordinate(v.path(1).asDouble(), v.path(0).asDouble()));
		}
	}

	private static String texto(JsonNode n, String campo) {
		JsonNode v = n.path(campo);
		if (v.isMissingNode() || v.isNull()) {
			return null;
		}
		String s = v.asString("").trim();
		return s.isEmpty() ? null : s;
	}

	private static LocalDate fecha(JsonNode n, String campo) {
		String s = texto(n, campo);
		try {
			return s == null ? null : LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
		} catch (DateTimeParseException e) {
			return null;
		}
	}
}
