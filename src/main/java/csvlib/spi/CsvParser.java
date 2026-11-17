package csvlib.spi;

import java.util.List;

/**
 * Contrato de parseo de texto CSV.
 *
 * <p>Un parser transforma texto en registros. No conoce archivos, no conoce el
 * modelo {@link csvlib.model.CsvTable} y no imprime nada: esa separación
 * permite reemplazarlo por otra sintaxis (por ejemplo, punto y coma) sin
 * tocar el resto de la librería.</p>
 *
 * <p><strong>Contrato:</strong></p>
 * <ul>
 *   <li>{@link #parse(String)} nunca devuelve {@code null}.</li>
 *   <li>Cada registro es una lista no nula de campos no nulos.</li>
 *   <li>El primer registro, si existe, se interpreta como encabezado.</li>
 *   <li>Los campos conservan su contenido; el parser no recorta espacios.</li>
 * </ul>
 */
public interface CsvParser {

    /**
     * Identificador único del parser dentro de una instancia de la librería.
     *
     * <p>Los identificadores {@code "comma"} y {@code "semicolon"} están
     * reservados por la distribución de ejemplo.</p>
     *
     * @return identificador corto y estable
     */
    String id();

    /**
     * Convierte el contenido completo de un CSV en registros.
     *
     * @param content texto CSV; puede estar vacío
     * @return registros en orden de aparición, nunca {@code null}
     * @throws csvlib.CsvFormatException si el texto no respeta la sintaxis
     */
    List<List<String>> parse(String content);
}
