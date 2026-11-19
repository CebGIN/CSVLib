package csvlib.extension;

import csvlib.CsvException;
import csvlib.spi.CsvParser;
import csvlib.spi.ExtensionProvider;
import csvlib.spi.TableFormatter;
import csvlib.spi.TableTransformer;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

/**
 * Descubre extensiones mediante {@link ServiceLoader}.
 *
 * <p>Cada extensión se declara en un archivo
 * {@code META-INF/services/<nombre-completo-de-la-interfaz>} con el nombre
 * completo de su clase. El archivo viaja con el JAR o directorio de clases de
 * la extensión, sin modificar el código de la librería.</p>
 *
 * <p>Esta clase solo se ocupa del descubrimiento. No decide prioridades, no
 * valida identificadores duplicados y no ejecuta extensiones: esas tareas
 * pertenecen a {@link csvlib.CsvLib.Builder} y {@link csvlib.CsvLib}.</p>
 */
public final class ServiceLoaderExtensionProvider implements ExtensionProvider {

    private final List<CsvParser> parsers;
    private final List<TableTransformer> transformers;
    private final List<TableFormatter> formatters;

    /**
     * Carga usando el {@code ClassLoader} de contexto del hilo actual.
     */
    public ServiceLoaderExtensionProvider() {
        this(Thread.currentThread().getContextClassLoader());
    }

    /**
     * Carga usando un {@code ClassLoader} explícito.
     *
     * @param classLoader cargador de clases; si es {@code null} se usa el de
     *                    esta clase
     */
    public ServiceLoaderExtensionProvider(ClassLoader classLoader) {
        ClassLoader loader = classLoader != null
                ? classLoader
                : ServiceLoaderExtensionProvider.class.getClassLoader();
        this.parsers = load(CsvParser.class, loader);
        this.transformers = load(TableTransformer.class, loader);
        this.formatters = load(TableFormatter.class, loader);
    }

    private static <T> List<T> load(Class<T> type, ClassLoader classLoader) {
        try {
            List<T> result = new ArrayList<>();
            for (T extension : ServiceLoader.load(type, classLoader)) {
                result.add(extension);
            }
            return List.copyOf(result);
        } catch (ServiceConfigurationError | LinkageError error) {
            throw new CsvException(
                    "No se pudieron cargar las extensiones de " + type.getName(), error);
        }
    }

    @Override
    public List<CsvParser> parsers() {
        return parsers;
    }

    @Override
    public List<TableTransformer> transformers() {
        return transformers;
    }

    @Override
    public List<TableFormatter> formatters() {
        return formatters;
    }
}
