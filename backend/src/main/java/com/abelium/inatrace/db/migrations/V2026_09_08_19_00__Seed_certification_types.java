package com.abelium.inatrace.db.migrations;

import com.abelium.inatrace.components.flyway.JpaMigration;
import com.abelium.inatrace.db.entities.codebook.CertificationType;
import org.springframework.core.env.Environment;

import jakarta.persistence.EntityManager;

/**
 * Siembra el catálogo de certificaciones con los cuatro tipos que hasta ahora vivían como
 * lista fija en el código del frontend.
 *
 * <p><b>Los códigos son exactamente los que ya se guardaban</b>, porque las certificaciones
 * existentes los tienen escritos: cambiar uno dejaría esos registros apuntando a un sello que
 * no existe. A partir de acá la institución añade los suyos —sellos de café, denominaciones de
 * origen— desde la administración, sin tocar código.</p>
 */
public class V2026_09_08_19_00__Seed_certification_types implements JpaMigration {

	@Override
	public void migrate(EntityManager em, Environment environment) throws Exception {

		Long existentes = em.createQuery("SELECT COUNT(ct) FROM CertificationType ct", Long.class)
				.getSingleResult();

		if (existentes != null && existentes > 0) {
			return;
		}

		sembrar(em, "EU_ORGANIC", "EU Organic",
				"Organic production certified under European Union rules.", 10);
		sembrar(em, "RAINFOREST_ALLIANCE", "Rainforest Alliance",
				"Sustainable agriculture certification.", 20);
		sembrar(em, "CARBON_NEUTRAL", "Carbon Neutral",
				"Net zero greenhouse gas emissions.", 30);
		sembrar(em, "FAIRTRADE", "Fairtrade",
				"Fair trade certification.", 40);
	}

	private void sembrar(EntityManager em, String code, String label, String description, int sortOrder) {

		CertificationType tipo = new CertificationType(code, label);
		tipo.setDescription(description);
		tipo.setEnabled(true);
		tipo.setSortOrder(sortOrder);
		em.persist(tipo);
	}
}
