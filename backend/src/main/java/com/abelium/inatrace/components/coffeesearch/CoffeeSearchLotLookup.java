package com.abelium.inatrace.components.coffeesearch;

import com.abelium.inatrace.components.integrations.ApiExternalLot;
import com.abelium.inatrace.components.integrations.ApiExternalLot.CoffeeState;
import com.abelium.inatrace.components.integrations.ExternalSourceException;
import com.abelium.inatrace.components.integrations.LotLookup;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.FUENTE;
import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.fecha;
import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.numero;
import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.texto;
import static com.abelium.inatrace.components.coffeesearch.CoffeeSearchClient.textos;

/** Lotes de <b>Coffee Search</b> (ANACAFÉ): las ofertas de café de una unidad productiva. */
@Service
@ConditionalOnProperty(name = "INATrace.integrations.coffeeSearch.enabled", havingValue = "true")
public class CoffeeSearchLotLookup implements LotLookup {

	private static final int POR_PAGINA = 200;
	/** Freno por si el servicio informa mal cuántas páginas tiene. */
	private static final int PAGINAS_MAXIMAS = 25;

	private final CoffeeSearchClient cliente;

	CoffeeSearchLotLookup(CoffeeSearchClient cliente) {
		this.cliente = cliente;
	}

	@Override
	public List<ApiExternalLot> findAvailableByProducer(String producerCode) {

		List<ApiExternalLot> lotes = new ArrayList<>();
		if (producerCode == null || producerCode.isBlank()) {
			return lotes;
		}

		int totalPaginas = 1;
		for (int pagina = 1; pagina <= totalPaginas && pagina <= PAGINAS_MAXIMAS; pagina++) {

			Optional<JsonNode> respuesta = cliente.consultar(Map.of(
					"unidadProductiva", producerCode.trim(),
					"estado", "disponible",
					"pagina", String.valueOf(pagina),
					"porPagina", String.valueOf(POR_PAGINA)), "lotes");
			if (respuesta.isEmpty()) {
				break;
			}
			if (!respuesta.get().path("datos").isArray()) {
				throw new ExternalSourceException(FUENTE, "Coffee Search sent an unexpected list of lots", null);
			}
			respuesta.get().path("datos").forEach(l -> lotes.add(aLote(l)));
			totalPaginas = respuesta.get().path("totalPaginas").asInt(1);
		}
		// Aunque no respete el filtro de estado, no se ofrece uno vendido o dado de baja.
		return lotes.stream().filter(ApiExternalLot::isAvailable).toList();
	}

	@Override
	public Optional<ApiExternalLot> findByCode(String lotCode) {
		return lotCode == null || lotCode.isBlank()
				? Optional.empty()
				: cliente.consultar("lotes", lotCode.trim()).map(CoffeeSearchLotLookup::aLote);
	}

	@Override
	public String sourceName() {
		return FUENTE;
	}

	private static ApiExternalLot aLote(JsonNode n) {

		ApiExternalLot lote = new ApiExternalLot();
		lote.setCode(texto(n, "codigo"));
		if (lote.getCode() == null) {
			throw new ExternalSourceException(FUENTE, "Coffee Search sent a lot without code", null);
		}
		lote.setProducerCodes(textos(n, "unidadesProductivas"));
		lote.setCoffeeState(aEstadoDelCafe(texto(n, "estadoCafe")));
		lote.setSpecies(texto(n, "especie"));
		lote.setQuantity(numero(n, "cantidad"));
		lote.setUnit(texto(n, "unidadMedida"));
		lote.setKilosPerUnit(numero(n, "kilosPorUnidad"));
		lote.setProductionDate(fecha(n, "fechaProduccion"));
		lote.setExpiresOn(fecha(n, "venceEl"));
		lote.setAvailable("disponible".equalsIgnoreCase(texto(n, "estado")));
		return lote;
	}

	private static CoffeeState aEstadoDelCafe(String valor) {
		return switch (valor == null ? "" : valor.toLowerCase()) {
			case "cereza" -> CoffeeState.CHERRY;
			case "pergamino" -> CoffeeState.PARCHMENT;
			case "oro" -> CoffeeState.GREEN;
			default -> null;
		};
	}
}
