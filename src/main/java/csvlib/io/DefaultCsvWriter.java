package csvlib.io;

import csvlib.CsvException;
import csvlib.model.CsvTable;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Implementación por defecto de {@link CsvWriter}.
 *
 * <p>Escribe UTF-8 con delimitador configurable (coma por defecto). Aplica
 * entrecomillado mínimo: solo cuando el valor contiene el delimitador, una
 * comilla doble o un salto de línea. Una celda vacía en una tabla de una sola
 * columna se escribe como {@code ""} para distinguirla de una línea en blanco.</p>
 *
 * <p>La configuración de delimitador y fin de línea permite reutilizar la
 * clase para formatos derivados sin heredar ni duplicar la lógica de escape.</p>
 */
public final class DefaultCsvWriter implements CsvWriter {

    private static final String DEFAULT_LINE_SEPARATOR = "\n";

    private final char delimiter;
    private final String lineSeparator;

    /**
     * Crea un escritor con coma y fin de línea {@code \n}.
     */
    public DefaultCsvWriter() {
        this(',', DEFAULT_LINE_SEPARATOR);
    }

    /**
     * Crea un escritor con el delimitador indicado y fin de línea {@code \n}.
     *
     * @param delimiter carácter separador de campos
     */
    public DefaultCsvWriter(char delimiter) {
        this(delimiter, DEFAULT_LINE_SEPARATOR);
    }

    /**
     * Crea un escritor completamente configurado.
     *
     * @param delimiter     carácter separador de campos
     * @param lineSeparator separador de registros
     */
    public DefaultCsvWriter(char delimiter, String lineSeparator) {
        if (delimiter == '"' || delimiter == '\n' || delimiter == '\r') {
            throw new CsvException("El delimitador no puede ser comilla ni salto de línea");
        }
        if (lineSeparator == null || lineSeparator.isEmpty()) {
            throw new CsvException("El separador de línea no puede estar vacío");
        }
        this.delimiter = delimiter;
        this.lineSeparator = lineSeparator;
    }

    /**
     * @return carácter delimitador configurado
     */
    public char delimiter() {
        return delimiter;
    }

    /**
     * @return separador de registros configurado
     */
    public String lineSeparator() {
        return lineSeparator;
    }

    @Override
    public void write(CsvTable table, Path path) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(path, "path");
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                write(table, writer);
            }
        } catch (IOException exception) {
            throw new CsvException("No se pudo escribir el archivo CSV: " + path, exception);
        }
    }

    @Override
    public void write(CsvTable table, Writer writer) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(writer, "writer");
        try {
            boolean singleColumn = table.columnCount() == 1;
            writeRecord(table.headers(), singleColumn, writer);

            for (int row = 0; row < table.rowCount(); row++) {
                writer.write(lineSeparator);
                writeRecord(table.row(row), singleColumn, writer);
            }
        } catch (IOException exception) {
            throw new CsvException("No se pudo escribir el contenido CSV", exception);
        }
    }

    @Override
    public String toCsv(CsvTable table) {
        StringWriter writer = new StringWriter();
        write(table, writer);
        return writer.toString();
    }

    private void writeRecord(List<String> cells, boolean singleColumn, Writer writer)
            throws IOException {
        for (int column = 0; column < cells.size(); column++) {
            if (column > 0) {
                writer.write(delimiter);
            }
            writer.write(encode(cells.get(column), singleColumn));
        }
    }

    private String encode(String value, boolean singleColumn) {
        String safe = value == null ? "" : value;
        boolean quote = (safe.isEmpty() && singleColumn)
                || safe.indexOf(delimiter) >= 0
                || safe.indexOf('"') >= 0
                || safe.indexOf('\n') >= 0
                || safe.indexOf('\r') >= 0;
        if (!quote) {
            return safe;
        }
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
