package com.abelium.inatrace.components.integrations;

/**
 * El sistema externo no respondió, o respondió algo que no se puede usar.
 *
 * <p>Existe para no confundir una falla con un resultado vacío: «no se pudo consultar» y
 * «no hay ninguno» le piden cosas distintas a quien está frente a la pantalla.
 */
public class ExternalSourceException extends RuntimeException {

	private final String source;

	public ExternalSourceException(String source, String message, Throwable cause) {
		super(message, cause);
		this.source = source;
	}

	public String getSource() { return source; }
}
