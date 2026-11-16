package csvlib;

/**
 * Excepción base de la librería CSV.
 *
 * <p>Se utiliza para errores de uso de la API, de configuración de extensiones
 * y de entrada/salida. Los errores de sintaxis del CSV usan
 * {@link CsvFormatException}, que es una especialización de esta clase.</p>
 */
public class CsvException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Crea una excepción con un mensaje descriptivo.
     *
     * @param message detalle del error
     */
    public CsvException(String message) {
        super(message);
    }

    /**
     * Crea una excepción con un mensaje y una causa subyacente.
     *
     * @param message detalle del error
     * @param cause   causa original
     */
    public CsvException(String message, Throwable cause) {
        super(message, cause);
    }
}
