package com.abelium.inatrace.components.integrations;

/**
 * Productor tal como lo devuelve un sistema externo, antes de mapearlo al modelo de INATrace.
 * Se mantiene deliberadamente mínimo: cada integración traduce su propia respuesta a esto.
 */
public class ApiExternalProducer {

	private String externalId;
	private String affiliateCode;
	private String name;
	private String source;

	public ApiExternalProducer() {
	}

	public ApiExternalProducer(String externalId, String affiliateCode, String name, String source) {
		this.externalId = externalId;
		this.affiliateCode = affiliateCode;
		this.name = name;
		this.source = source;
	}

	public String getExternalId() { return externalId; }
	public void setExternalId(String externalId) { this.externalId = externalId; }

	public String getAffiliateCode() { return affiliateCode; }
	public void setAffiliateCode(String affiliateCode) { this.affiliateCode = affiliateCode; }

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public String getSource() { return source; }
	public void setSource(String source) { this.source = source; }
}
