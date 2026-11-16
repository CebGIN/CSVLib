package csvlib;

/**
 * Indica que el contenido recibido no respeta la sintaxis CSV esperada por un
 * {@link csvlib.spi.CsvParser}.
 */
public class CsvFormatException extends CsvException {

    private static final long serialVersionUID = 1L;

    /**
     * Crea una excepción de formato.
     *
     * @param message detalle del error de sintaxis
     */
    public CsvFormatException(String message) {
        super(message);
    }
}
