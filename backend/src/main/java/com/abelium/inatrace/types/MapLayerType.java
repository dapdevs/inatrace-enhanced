package com.abelium.inatrace.types;

/**
 * Type of the external geospatial service that backs a map layer.
 *
 * <p>Determines how the frontend adds the layer to the map and which fields of
 * the catalog entry are required.</p>
 */
public enum MapLayerType {

	/**
	 * OGC Web Map Service. Requires the layer name inside the service.
	 */
	WMS,

	/**
	 * ArcGIS REST map service exposing pre-rendered tiles.
	 */
	ARCGIS_REST,

	/**
	 * Remote GeoJSON document rendered as vector features.
	 */
	GEOJSON,

	/**
	 * Plain XYZ raster tile template, e.g. https://host/{z}/{x}/{y}.png
	 */
	XYZ
}
