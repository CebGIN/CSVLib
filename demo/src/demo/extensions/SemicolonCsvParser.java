package demo.extensions;

import csvlib.parse.DelimitedCsvParser;

/**
 * Extensión de ejemplo: parser para archivos separados por punto y coma.
 *
 * <p>Vive fuera del paquete {@code csvlib}. Reutiliza la máquina de estados de
 * {@link DelimitedCsvParser} y solo cambia identificador y delimitador. Se
 * registra en {@code META-INF/services/csvlib.spi.CsvParser}.</p>
 */
public final class SemicolonCsvParser extends DelimitedCsvParser {

    public SemicolonCsvParser() {
        super("semicolon", ';');
    }
}
