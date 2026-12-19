package com.abelium.inatrace.components.arcgis;

import com.abelium.inatrace.components.integrations.ApiExternalPlotCoordinate;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Separa una geometría de ArcGIS en los terrenos que la componen.
 *
 * <p>ArcGIS entrega un polígono de varias partes como una lista plana de anillos, donde se
 * mezclan los contornos y los agujeros. La norma de Esri los distingue por el sentido de giro,
 * pero no todos los servicios la respetan, así que acá se decide por <b>contención</b>: un
 * anillo dentro de un contorno es un agujero, y uno dentro de un agujero vuelve a ser terreno.</p>
 */
final class ArcGisGeometry {

	private ArcGisGeometry() {
	}

	/**
	 * Un elemento por terreno: el contorno exterior de cada parte, o una sola coordenada si es
	 * un punto. Los agujeros se descartan, porque el modelo de parcela de INATrace es un
	 * contorno único. Sin geometría, la lista está vacía.
	 */
	static List<List<ApiExternalPlotCoordinate>> partes(JsonNode geometria) {

		List<List<ApiExternalPlotCoordinate>> partes = new ArrayList<>();

		if (geometria.path("rings").isArray()) {
			for (List<double[]> contorno : contornos(geometria.path("rings"))) {
				partes.add(contorno.stream().map(ArcGisGeometry::coordenada).toList());
			}
		} else if (geometria.path("points").isArray()) {
			vertices(geometria.path("points")).forEach(v -> partes.add(List.of(coordenada(v))));
		} else if (geometria.path("x").isNumber() && geometria.path("y").isNumber()) {
			partes.add(List.of(coordenada(new double[] {geometria.path("x").asDouble(), geometria.path("y").asDouble()})));
		}
		return partes;
	}

	private static List<List<double[]>> contornos(JsonNode anillos) {

		List<List<double[]>> todos = new ArrayList<>();
		for (JsonNode anillo : anillos) {
			List<double[]> vertices = vertices(anillo);
			if (!vertices.isEmpty()) {
				todos.add(vertices);
			}
		}
		if (todos.size() <= 1) {
			return todos;
		}

		// Restos de edición sin superficie: no son un terreno.
		List<List<double[]>> conArea = todos.stream().filter(a -> area(a) > 0).toList();
		if (conArea.isEmpty()) {
			return todos.subList(0, 1);
		}

		List<List<double[]>> contornos = new ArrayList<>();
		for (List<double[]> anillo : conArea) {
			double[] interior = puntoInterior(anillo);
			long loContienen = conArea.stream()
					.filter(otro -> otro != anillo && area(otro) > area(anillo) && contiene(otro, interior))
					.count();
			if (loContienen % 2 == 0) {
				contornos.add(anillo);
			}
		}
		return contornos;
	}

	/** Vértices [longitud, latitud], en ese orden. */
	private static List<double[]> vertices(JsonNode lista) {

		List<double[]> vertices = new ArrayList<>();
		for (JsonNode v : lista) {
			if (v.path(0).isNumber() && v.path(1).isNumber()) {
				vertices.add(new double[] {v.path(0).asDouble(), v.path(1).asDouble()});
			}
		}
		return vertices;
	}

	private static ApiExternalPlotCoordinate coordenada(double[] v) {
		return new ApiExternalPlotCoordinate(v[1], v[0]);
	}

	/** Área en grados cuadrados: solo sirve para comparar anillos entre sí. */
	private static double area(List<double[]> anillo) {

		// Relativa al primer vértice: con coordenadas absolutas, un terreno chico pierde precisión.
		double[] o = anillo.get(0);
		double suma = 0;
		for (int i = 0; i < anillo.size(); i++) {
			double[] a = anillo.get(i);
			double[] b = anillo.get((i + 1) % anillo.size());
			suma += (a[0] - o[0]) * (b[1] - o[1]) - (b[0] - o[0]) * (a[1] - o[1]);
		}
		return Math.abs(suma / 2);
	}

	/**
	 * Un punto estrictamente dentro del anillo. No alcanza con uno de sus vértices, que puede
	 * estar sobre el borde del vecino: se corta el anillo a media altura entre dos vértices y se
	 * toma el medio del primer tramo interior.
	 */
	private static double[] puntoInterior(List<double[]> anillo) {

		double[] alturas = anillo.stream().mapToDouble(v -> v[1]).distinct().sorted().toArray();
		double y = alturas[0];
		double mayorSalto = 0;
		for (int i = 1; i < alturas.length; i++) {
			if (alturas[i] - alturas[i - 1] > mayorSalto) {
				mayorSalto = alturas[i] - alturas[i - 1];
				y = (alturas[i] + alturas[i - 1]) / 2;
			}
		}
		double[] cortes = cortes(anillo, y);
		return new double[] {(cortes[0] + cortes[1]) / 2, y};
	}

	private static boolean contiene(List<double[]> anillo, double[] punto) {

		long aLaDerecha = 0;
		for (double x : cortes(anillo, punto[1])) {
			if (x > punto[0]) {
				aLaDerecha++;
			}
		}
		return aLaDerecha % 2 == 1;
	}

	/** Longitudes donde el borde del anillo cruza una latitud, de oeste a este. */
	private static double[] cortes(List<double[]> anillo, double y) {

		List<Double> cortes = new ArrayList<>();
		for (int i = 0; i < anillo.size(); i++) {
			double[] a = anillo.get(i);
			double[] b = anillo.get((i + 1) % anillo.size());
			if ((a[1] > y) != (b[1] > y)) {
				cortes.add(a[0] + (y - a[1]) / (b[1] - a[1]) * (b[0] - a[0]));
			}
		}
		return cortes.stream().mapToDouble(Double::doubleValue).sorted().toArray();
	}
}
