package csvlib.io;

import csvlib.model.CsvTable;

import java.io.Reader;
import java.nio.file.Path;

/**
 * Contrato de lectura de CSV.
 *
 * <p>La interfaz separa “leer un origen” de “parsear el texto”. Un
 * {@link csvlib.spi.CsvParser} puede cambiarse sin tocar la lectura, y una
 * implementación de esta interfaz puede leer de otra fuente sin cambiar el
 * parser.</p>
 */
public interface CsvReader {

    /**
     * Lee un archivo UTF-8 y construye la tabla. El primer registro es el
     * encabezado.
     *
     * @param path ruta del archivo
     * @return tabla resultante
     * @throws csvlib.CsvException si hay un error de E/S o de formato
     */
    CsvTable read(Path path);

    /**
     * Lee desde un {@link Reader} ya abierto. El llamador conserva la
     * responsabilidad de cerrarlo.
     *
     * @param reader origen de caracteres
     * @return tabla resultante
     * @throws csvlib.CsvException si hay un error de E/S o de formato
     */
    CsvTable read(Reader reader);
}
