package csvlib.io;

import csvlib.spi.CsvParser;

/**
 * Fábrica de {@link CsvReader} a partir de un parser.
 *
 * <p>Es una interfaz funcional deliberadamente pequeña: permite que
 * {@link csvlib.CsvLib} seleccione un parser en tiempo de ejecución sin
 * depender de la clase concreta {@link DefaultCsvReader}. El cableado por
 * defecto es {@code DefaultCsvReader::new}; una prueba puede sustituirlo por
 * un lector simulado.</p>
 */
@FunctionalInterface
public interface ReaderFactory {

    /**
     * Crea un lector que use el parser indicado.
     *
     * @param parser parser a utilizar
     * @return lector configurado
     */
    CsvReader create(CsvParser parser);
}
