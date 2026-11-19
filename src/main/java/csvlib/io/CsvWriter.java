package csvlib.io;

import csvlib.model.CsvTable;

import java.io.Writer;
import java.nio.file.Path;

/**
 * Contrato de escritura de una tabla CSV.
 *
 * <p>Es la contraparte de {@link CsvReader}: separa la serialización del modelo
 * y de la presentación en consola. Un escritor puede guardar en un archivo,
 * escribir en un {@link Writer} ya abierto o devolver el texto CSV.</p>
 *
 * <p><strong>Contrato:</strong> el texto generado no incluye BOM ni salto de
 * línea final. Los campos se entrecomillan cuando contienen el delimitador,
 * comillas o saltos de línea. {@link #write(CsvTable, Writer)} no cierra el
 * writer recibido: su ciclo de vida pertenece al llamador.</p>
 */
public interface CsvWriter {

    /**
     * Escribe la tabla en un archivo UTF-8.
     *
     * @param table tabla a escribir
     * @param path  archivo de destino
     * @throws csvlib.CsvException si no se puede escribir
     */
    void write(CsvTable table, Path path);

    /**
     * Escribe la tabla en un writer abierto.
     *
     * @param table  tabla a escribir
     * @param writer destino de caracteres
     * @throws csvlib.CsvException si ocurre un error de escritura
     */
    void write(CsvTable table, Writer writer);

    /**
     * Serializa la tabla a un {@code String}.
     *
     * @param table tabla a serializar
     * @return texto CSV sin salto de línea final
     */
    String toCsv(CsvTable table);
}
