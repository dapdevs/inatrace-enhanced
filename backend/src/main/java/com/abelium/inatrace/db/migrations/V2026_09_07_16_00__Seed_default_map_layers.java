package com.abelium.inatrace.db.migrations;

import com.abelium.inatrace.components.flyway.JpaMigration;
import com.abelium.inatrace.db.entities.codebook.MapLayer;
import com.abelium.inatrace.types.MapLayerType;
import org.springframework.core.env.Environment;

import jakarta.persistence.EntityManager;

/**
 * Seeds the map layer catalog with one working example per service type, so the
 * layer control has something to render before an institution loads its own
 * sources.
 *
 * <p>All three endpoints are public and were verified to respond. They are
 * examples of the mechanism, not a recommendation of data sources: ANACAFE
 * replaces them with its own forest cover and deforestation layers from the
 * administration screen.</p>
 */
public class V2026_09_07_16_00__Seed_default_map_layers implements JpaMigration {

	@Override
	public void migrate(EntityManager em, Environment environment) throws Exception {

		Long existing = em.createQuery("SELECT COUNT(ml) FROM MapLayer ml", Long.class).getSingleResult();
		if (existing != null && existing > 0) {
			return;
		}

		// XYZ raster tiles.
		MapLayer osm = new MapLayer("OSM_STREETS", "OpenStreetMap");
		osm.setType(MapLayerType.XYZ);
		osm.setUrl("https://tile.openstreetmap.org/{z}/{x}/{y}.png");
		osm.setDescription("Street reference base map.");
		osm.setAttribution("© OpenStreetMap contributors");
		osm.setOpacity(1.0);
		osm.setVisibleByDefault(false);
		osm.setEnabled(true);
		osm.setSortOrder(10);
		em.persist(osm);

		// ArcGIS REST tiled map service, the same protocol ANACAFE's ArcGIS Enterprise exposes.
		MapLayer imagery = new MapLayer("ESRI_WORLD_IMAGERY", "Satellite imagery");
		imagery.setType(MapLayerType.ARCGIS_REST);
		imagery.setUrl("https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer");
		imagery.setDescription("High resolution satellite imagery, useful for checking plot boundaries.");
		imagery.setAttribution("Esri, Maxar, Earthstar Geographics");
		imagery.setOpacity(1.0);
		imagery.setVisibleByDefault(false);
		imagery.setEnabled(true);
		imagery.setSortOrder(20);
		em.persist(imagery);

		// OGC WMS, the protocol most public forest monitoring services expose.
		MapLayer trueColor = new MapLayer("NASA_GIBS_TRUE_COLOR", "Satellite composite (MODIS)");
		trueColor.setType(MapLayerType.WMS);
		trueColor.setUrl("https://gibs.earthdata.nasa.gov/wms/epsg3857/best/wms.cgi");
		trueColor.setLayerName("MODIS_Terra_CorrectedReflectance_TrueColor");
		trueColor.setDescription("Daily satellite composite. Example of a WMS source, the protocol used by most "
				+ "forest cover services.");
		trueColor.setAttribution("NASA EOSDIS GIBS");
		trueColor.setOpacity(0.7);
		trueColor.setVisibleByDefault(false);
		trueColor.setEnabled(true);
		trueColor.setSortOrder(30);
		em.persist(trueColor);
	}
}
