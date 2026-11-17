package csvlib.parse;

import csvlib.CsvException;
import csvlib.CsvFormatException;
import csvlib.spi.CsvParser;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser CSV delimitado con soporte para campos entre comillas dobles.
 *
 * <p>Reglas implementadas:</p>
 * <ul>
 *   <li>El delimitador es configurable en el constructor.</li>
 *   <li>Un campo puede encerrarse entre {@code "}; dentro se permiten
 *       delimitadores, saltos de línea y la secuencia {@code ""} para
 *       representar una comilla literal.</li>
 *   <li>Se aceptan finales de línea {@code \n} y {@code \r\n}.</li>
 *   <li>Las líneas completamente vacías se ignoran.</li>
 *   <li>Si el texto comienza con BOM UTF-8, se descarta.</li>
 * </ul>
 *
 * <p>La clase es abierta ({@code non-final}) para que una extensión pueda
 * reutilizar la máquina de estados cambiando solo el identificador y el
 * delimitador, como hace {@code demo.extensions.SemicolonCsvParser}. No
 * contiene lógica de archivos ni de tabla: su única responsabilidad es
 * tokenizar.</p>
 */
public class DelimitedCsvParser implements CsvParser {

    private final String id;
    private final char delimiter;

    /**
     * @param id        identificador único del parser
     * @param delimiter carácter separador de campos
     */
    public DelimitedCsvParser(String id, char delimiter) {
        if (id == null || id.isBlank()) {
            throw new CsvException("El id del parser no puede estar vacío");
        }
        if (delimiter == '"' || delimiter == '\n' || delimiter == '\r') {
            throw new CsvException("El delimitador no puede ser comilla ni salto de línea");
        }
        this.id = id;
        this.delimiter = delimiter;
    }

    @Override
    public String id() {
        return id;
    }

    /**
     * @return carácter delimitador configurado
     */
    public char delimiter() {
        return delimiter;
    }

    @Override
    public List<List<String>> parse(String content) {
        if (content == null) {
            throw new CsvFormatException("El contenido CSV no puede ser null");
        }

        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldStarted = false;
        int line = 1;
        int i = content.startsWith("\uFEFF") ? 1 : 0;

        while (i < content.length()) {
            char current = content.charAt(i);

            if (inQuotes) {
                if (current == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i += 2;
                    } else {
                        inQuotes = false;
                        i++;
                    }
                } else {
                    if (current == '\n') {
                        line++;
                    }
                    field.append(current);
                    i++;
                }
                continue;
            }

            if (current == '"' && field.length() == 0) {
                inQuotes = true;
                fieldStarted = true;
                i++;
            } else if (current == delimiter) {
                record.add(field.toString());
                field.setLength(0);
                fieldStarted = false;
                i++;
            } else if (current == '\n' || current == '\r') {
                if (current == '\r' && i + 1 < content.length()
                        && content.charAt(i + 1) == '\n') {
                    i++;
                }
                i++;
                line++;

                if (record.isEmpty() && field.length() == 0 && !fieldStarted) {
                    // Línea totalmente vacía: no genera un registro.
                    continue;
                }
                record.add(field.toString());
                field.setLength(0);
                fieldStarted = false;
                records.add(record);
                record = new ArrayList<>();
            } else {
                field.append(current);
                fieldStarted = true;
                i++;
            }
        }

        if (inQuotes) {
            throw new CsvFormatException(
                    "Comilla doble sin cerrar; se llegó al final del contenido en la línea "
                            + line);
        }

        if (!(record.isEmpty() && field.length() == 0 && !fieldStarted)) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }
}
