package csvlib.io;

import csvlib.CsvException;
import csvlib.model.CsvTable;
import csvlib.spi.CsvParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Implementación por defecto de {@link CsvReader}.
 *
 * <p>Sus dos responsabilidades están acotadas a la lectura: abrir el archivo
 * con UTF-8 y separar el primer registro como encabezado. La tokenización se
 * delega por completo en el {@link CsvParser} inyectado.</p>
 */
public final class DefaultCsvReader implements CsvReader {

    private final CsvParser parser;

    /**
     * @param parser parser que interpretará el texto
     */
    public DefaultCsvReader(CsvParser parser) {
        this.parser = Objects.requireNonNull(parser, "parser");
    }

    @Override
    public CsvTable read(Path path) {
        if (path == null) {
            throw new CsvException("La ruta del archivo no puede ser null");
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return read(reader);
        } catch (IOException exception) {
            throw new CsvException("No se pudo leer el archivo CSV: " + path, exception);
        }
    }

    @Override
    public CsvTable read(Reader reader) {
        if (reader == null) {
            throw new CsvException("El Reader no puede ser null");
        }
        StringBuilder content = new StringBuilder();
        char[] buffer = new char[4096];
        try {
            int read;
            while ((read = reader.read(buffer)) != -1) {
                content.append(buffer, 0, read);
            }
        } catch (IOException exception) {
            throw new CsvException("No se pudo leer el contenido CSV", exception);
        }

        List<List<String>> records = parser.parse(content.toString());
        if (records == null) {
            throw new CsvException("El parser '" + parser.id() + "' devolvió null");
        }
        if (records.isEmpty()) {
            return new CsvTable(List.of(), List.of());
        }
        List<String> headers = records.get(0);
        List<List<String>> rows = records.subList(1, records.size());
        return new CsvTable(headers, rows);
    }
}
