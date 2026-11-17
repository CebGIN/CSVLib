package csvlib.spi;

import csvlib.model.CsvTable;

/**
 * Contrato de presentación de una tabla.
 *
 * <p>El formateador produce el texto final que se muestra en pantalla. No
 * imprime ni escribe archivos: devolver el texto permite reutilizarlo en una
 * consola, un archivo o una prueba automatizada.</p>
 *
 * <p><strong>Contrato:</strong> {@link #format(CsvTable)} nunca devuelve
 * {@code null}. El texto no incluye un salto de línea final; la fachada
 * {@link csvlib.CsvLib#print(csvlib.model.CsvTable, String)} agrega el salto
 * al imprimir.</p>
 */
public interface TableFormatter {

    /**
     * Identificador único del formateador.
     *
     * @return identificador corto y estable
     */
    String id();

    /**
     * Convierte la tabla en texto.
     *
     * @param table tabla a presentar, nunca {@code null}
     * @return representación textual sin salto de línea final
     */
    String format(CsvTable table);
}
