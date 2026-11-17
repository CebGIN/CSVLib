package csvlib.spi;

import java.util.List;

/**
 * Fuente de extensiones de la librería.
 *
 * <p>Abstrae <em>de dónde</em> salen los parsers, transformadores y
 * formateadores. La implementación incluida usa {@link java.util.ServiceLoader},
 * pero una aplicación podría inyectar un proveedor propio (por ejemplo, para
 * pruebas o para cargar extensiones desde un directorio).</p>
 */
public interface ExtensionProvider {

    /**
     * Parsers aportados por las extensiones.
     *
     * @return lista no nula, posiblemente vacía
     */
    List<CsvParser> parsers();

    /**
     * Transformadores aportados por las extensiones.
     *
     * @return lista no nula, posiblemente vacía
     */
    List<TableTransformer> transformers();

    /**
     * Formateadores aportados por las extensiones.
     *
     * @return lista no nula, posiblemente vacía
     */
    List<TableFormatter> formatters();
}
