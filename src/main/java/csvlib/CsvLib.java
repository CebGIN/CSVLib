package csvlib;

import csvlib.extension.ServiceLoaderExtensionProvider;
import csvlib.format.AlignedTableFormatter;
import csvlib.io.CsvReader;
import csvlib.io.CsvWriter;
import csvlib.io.DefaultCsvReader;
import csvlib.io.DefaultCsvWriter;
import csvlib.io.ReaderFactory;
import csvlib.model.CsvTable;
import csvlib.parse.DelimitedCsvParser;
import csvlib.spi.CsvParser;
import csvlib.spi.ExtensionProvider;
import csvlib.spi.TableFormatter;
import csvlib.spi.TableTransformer;

import java.io.Writer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Fachada de la librería CSV.
 *
 * <p>Orquesta la lectura, la cadena de transformadores, la presentación y la
 * escritura. La clase no sabe parsear, leer archivos, transformar filas,
 * dibujar tablas ni serializar CSV: delega cada tarea en los contratos de
 * {@code csvlib.spi} y {@code csvlib.io}.</p>
 *
 * <p>Hay dos configuraciones listas para usar:</p>
 * <ul>
 *   <li>{@link #bare()}: solo implementaciones base, sin extensiones. Útil como
 *       línea de base y para pruebas deterministas.</li>
 *   <li>{@link #standard()}: implementaciones base más todo lo descubierto por
 *       {@link java.util.ServiceLoader}.</li>
 * </ul>
 *
 * <p>Una instancia es inmutable y puede compartirse entre hilos. Las tablas
 * que produce sí son mutables y pertenecen al llamador.</p>
 */
public final class CsvLib {

    private static final String DEFAULT_PARSER_ID = "comma";
    private static final String DEFAULT_FORMATTER_ID = "aligned";

    private final Map<String, CsvParser> parsers;
    private final List<TableTransformer> transformers;
    private final Map<String, TableFormatter> formatters;
    private final String defaultParserId;
    private final String defaultFormatterId;
    private final ReaderFactory readerFactory;
    private final CsvWriter writer;

    private CsvLib(Builder builder) {
        this.parsers = Collections.unmodifiableMap(new LinkedHashMap<>(builder.parsers));
        this.formatters = Collections.unmodifiableMap(new LinkedHashMap<>(builder.formatters));
        this.defaultParserId = builder.defaultParserId;
        this.defaultFormatterId = builder.defaultFormatterId;
        this.readerFactory = builder.readerFactory;
        this.writer = builder.writer;

        if (this.parsers.isEmpty()) {
            throw new CsvException("Debe registrarse al menos un CsvParser");
        }
        if (this.formatters.isEmpty()) {
            throw new CsvException("Debe registrarse al menos un TableFormatter");
        }
        if (!this.parsers.containsKey(defaultParserId)) {
            throw new CsvException("El parser por defecto no está registrado: " + defaultParserId);
        }
        if (!this.formatters.containsKey(defaultFormatterId)) {
            throw new CsvException(
                    "El formateador por defecto no está registrado: " + defaultFormatterId);
        }
        if (readerFactory == null) {
            throw new CsvException("La fábrica de lectores no puede ser null");
        }
        if (writer == null) {
            throw new CsvException("El escritor CSV no puede ser null");
        }

        List<TableTransformer> sorted = new ArrayList<>(builder.transformers);
        sorted.sort(Comparator
                .comparingInt(TableTransformer::order)
                .thenComparing(TableTransformer::id));
        this.transformers = List.copyOf(sorted);
    }

    /**
     * Configuración base: parser de comas, formateador alineado y ningún
     * transformador.
     *
     * @return instancia sin extensiones
     */
    public static CsvLib bare() {
        return baseBuilder()
                .build();
    }

    /**
     * Configuración estándar: base más las extensiones descubiertas con
     * {@link java.util.ServiceLoader}.
     *
     * @return instancia con extensiones del classpath
     */
    public static CsvLib standard() {
        return standard(new ServiceLoaderExtensionProvider());
    }

    /**
     * Configuración estándar con un proveedor de extensiones explícito.
     *
     * @param provider fuente de extensiones
     * @return instancia con las extensiones indicadas
     */
    public static CsvLib standard(ExtensionProvider provider) {
        Objects.requireNonNull(provider, "provider");
        return baseBuilder()
                .addParsers(provider.parsers())
                .addTransformers(provider.transformers())
                .addFormatters(provider.formatters())
                .build();
    }

    /**
     * Constructor avanzado. El llamador debe registrar al menos un parser, un
     * formateador y elegir los identificadores por defecto.
     *
     * @return builder vacío
     */
    public static Builder builder() {
        return new Builder();
    }

    private static Builder baseBuilder() {
        return builder()
                .addParser(new DelimitedCsvParser(DEFAULT_PARSER_ID, ','))
                .addFormatter(new AlignedTableFormatter())
                .defaultParser(DEFAULT_PARSER_ID)
                .defaultFormatter(DEFAULT_FORMATTER_ID);
    }

    /**
     * Lee un archivo con el parser por defecto y aplica los transformadores.
     *
     * @param path ruta del CSV
     * @return tabla transformada
     */
    public CsvTable load(Path path) {
        return load(path, defaultParserId);
    }

    /**
     * Lee un archivo con el parser indicado y aplica los transformadores.
     *
     * @param path     ruta del CSV
     * @param parserId identificador de un parser registrado
     * @return tabla transformada
     */
    public CsvTable load(Path path, String parserId) {
        if (path == null) {
            throw new CsvException("La ruta del archivo no puede ser null");
        }
        CsvParser parser = parser(parserId);
        CsvReader reader = readerFactory.create(parser);
        CsvTable table = reader.read(path);

        for (TableTransformer transformer : transformers) {
            CsvTable input = table.copy();
            try {
                table = transformer.transform(input);
            } catch (RuntimeException exception) {
                throw new CsvException(
                        "Falló el transformador '" + transformer.id() + "'", exception);
            }
            if (table == null) {
                throw new CsvException(
                        "El transformador '" + transformer.id() + "' devolvió null");
            }
        }
        return table;
    }

    /**
     * Presenta una tabla con el formateador por defecto.
     *
     * @param table tabla a presentar
     * @return texto sin salto de línea final
     */
    public String render(CsvTable table) {
        return render(table, defaultFormatterId);
    }

    /**
     * Presenta una tabla con el formateador indicado.
     *
     * @param table       tabla a presentar
     * @param formatterId identificador de un formateador registrado
     * @return texto sin salto de línea final
     */
    public String render(CsvTable table, String formatterId) {
        if (table == null) {
            throw new CsvException("La tabla no puede ser null");
        }
        TableFormatter formatter = formatter(formatterId);
        String text;
        try {
            text = formatter.format(table);
        } catch (RuntimeException exception) {
            throw new CsvException(
                    "Falló el formateador '" + formatter.id() + "'", exception);
        }
        if (text == null) {
            throw new CsvException("El formateador '" + formatter.id() + "' devolvió null");
        }
        return text;
    }

    /**
     * Imprime una tabla en {@code System.out} con el formateador por defecto.
     *
     * @param table tabla a imprimir
     */
    public void print(CsvTable table) {
        print(table, defaultFormatterId);
    }

    /**
     * Imprime una tabla en {@code System.out} con el formateador indicado.
     *
     * @param table       tabla a imprimir
     * @param formatterId identificador de un formateador registrado
     */
    public void print(CsvTable table, String formatterId) {
        System.out.println(render(table, formatterId));
    }

    /**
     * Escribe una tabla en un archivo CSV UTF-8 con el escritor configurado.
     *
     * @param table tabla a escribir
     * @param path  archivo de destino; se crean los directorios intermedios si
     *              no existen
     */
    public void write(CsvTable table, Path path) {
        requireTable(table);
        if (path == null) {
            throw new CsvException("La ruta del archivo no puede ser null");
        }
        writer.write(table, path);
    }

    /**
     * Escribe una tabla en un {@link Writer} ya abierto. El llamador conserva
     * la responsabilidad de cerrarlo.
     *
     * @param table  tabla a escribir
     * @param target destino de caracteres
     */
    public void write(CsvTable table, Writer target) {
        requireTable(table);
        if (target == null) {
            throw new CsvException("El Writer de destino no puede ser null");
        }
        writer.write(table, target);
    }

    /**
     * Serializa una tabla a texto CSV con el escritor configurado.
     *
     * @param table tabla a serializar
     * @return texto CSV sin salto de línea final
     */
    public String toCsv(CsvTable table) {
        requireTable(table);
        String csv = writer.toCsv(table);
        if (csv == null) {
            throw new CsvException("El escritor CSV devolvió null");
        }
        return csv;
    }

    /**
     * @return identificadores de parsers registrados, en orden de registro
     */
    public Set<String> parserIds() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(parsers.keySet()));
    }

    /**
     * @return identificadores de formateadores registrados, en orden de registro
     */
    public Set<String> formatterIds() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(formatters.keySet()));
    }

    /**
     * @return transformadores en el orden en que se aplican
     */
    public List<TableTransformer> transformers() {
        return transformers;
    }

    /**
     * @return identificador del parser por defecto
     */
    public String defaultParserId() {
        return defaultParserId;
    }

    /**
     * @return identificador del formateador por defecto
     */
    public String defaultFormatterId() {
        return defaultFormatterId;
    }

    private static void requireTable(CsvTable table) {
        if (table == null) {
            throw new CsvException("La tabla no puede ser null");
        }
    }

    private CsvParser parser(String parserId) {
        CsvParser parser = parsers.get(parserId);
        if (parser == null) {
            throw new CsvException(
                    "Parser no registrado: '" + parserId + "'. Disponibles: " + parserIds());
        }
        return parser;
    }

    private TableFormatter formatter(String formatterId) {
        TableFormatter formatter = formatters.get(formatterId);
        if (formatter == null) {
            throw new CsvException(
                    "Formateador no registrado: '" + formatterId + "'. Disponibles: "
                            + formatterIds());
        }
        return formatter;
    }

    /**
     * Constructor paso a paso de {@link CsvLib}.
     *
     * <p>Los identificadores deben ser únicos dentro de cada tipo. Los valores
     * {@code "comma"} y {@code "aligned"} están reservados por la configuración
     * base; una extensión no puede reemplazarlos, pero sí puede aportar nuevos
     * identificadores y el llamador puede elegirlos explícitamente.</p>
     */
    public static final class Builder {

        private final Map<String, CsvParser> parsers = new LinkedHashMap<>();
        private final List<TableTransformer> transformers = new ArrayList<>();
        private final Map<String, TableFormatter> formatters = new LinkedHashMap<>();
        private String defaultParserId;
        private String defaultFormatterId;
        private ReaderFactory readerFactory = DefaultCsvReader::new;
        private CsvWriter writer = new DefaultCsvWriter();

        private Builder() {
        }

        /**
         * Registra un parser.
         *
         * @param parser parser a registrar
         * @return este builder
         */
        public Builder addParser(CsvParser parser) {
            Objects.requireNonNull(parser, "parser");
            String id = requireId(parser.id(), "parser");
            if (parsers.putIfAbsent(id, parser) != null) {
                throw new CsvException("Id de parser duplicado: '" + id + "'");
            }
            return this;
        }

        /**
         * Registra varios parsers.
         *
         * @param parsers parsers a registrar
         * @return este builder
         */
        public Builder addParsers(Collection<? extends CsvParser> parsers) {
            Objects.requireNonNull(parsers, "parsers");
            for (CsvParser parser : parsers) {
                addParser(parser);
            }
            return this;
        }

        /**
         * Registra un transformador.
         *
         * @param transformer transformador a registrar
         * @return este builder
         */
        public Builder addTransformer(TableTransformer transformer) {
            Objects.requireNonNull(transformer, "transformer");
            String id = requireId(transformer.id(), "transformador");
            for (TableTransformer registered : transformers) {
                if (registered.id().equals(id)) {
                    throw new CsvException("Id de transformador duplicado: '" + id + "'");
                }
            }
            transformers.add(transformer);
            return this;
        }

        /**
         * Registra varios transformadores.
         *
         * @param transformers transformadores a registrar
         * @return este builder
         */
        public Builder addTransformers(Collection<? extends TableTransformer> transformers) {
            Objects.requireNonNull(transformers, "transformers");
            for (TableTransformer transformer : transformers) {
                addTransformer(transformer);
            }
            return this;
        }

        /**
         * Registra un formateador.
         *
         * @param formatter formateador a registrar
         * @return este builder
         */
        public Builder addFormatter(TableFormatter formatter) {
            Objects.requireNonNull(formatter, "formatter");
            String id = requireId(formatter.id(), "formateador");
            if (formatters.putIfAbsent(id, formatter) != null) {
                throw new CsvException("Id de formateador duplicado: '" + id + "'");
            }
            return this;
        }

        /**
         * Registra varios formateadores.
         *
         * @param formatters formateadores a registrar
         * @return este builder
         */
        public Builder addFormatters(Collection<? extends TableFormatter> formatters) {
            Objects.requireNonNull(formatters, "formatters");
            for (TableFormatter formatter : formatters) {
                addFormatter(formatter);
            }
            return this;
        }

        /**
         * Define el parser usado por {@link CsvLib#load(Path)}.
         *
         * @param parserId identificador registrado
         * @return este builder
         */
        public Builder defaultParser(String parserId) {
            this.defaultParserId = requireId(parserId, "parser por defecto");
            return this;
        }

        /**
         * Define el formateador usado por {@link CsvLib#render(CsvTable)} y
         * {@link CsvLib#print(CsvTable)}.
         *
         * @param formatterId identificador registrado
         * @return este builder
         */
        public Builder defaultFormatter(String formatterId) {
            this.defaultFormatterId = requireId(formatterId, "formateador por defecto");
            return this;
        }

        /**
         * Sustituye la fábrica de lectores.
         *
         * @param readerFactory fábrica a usar
         * @return este builder
         */
        public Builder readerFactory(ReaderFactory readerFactory) {
            this.readerFactory = Objects.requireNonNull(readerFactory, "readerFactory");
            return this;
        }

        /**
         * Sustituye el escritor CSV. El valor por defecto escribe con coma y
         * UTF-8.
         *
         * @param writer escritor a usar
         * @return este builder
         */
        public Builder writer(CsvWriter writer) {
            this.writer = Objects.requireNonNull(writer, "writer");
            return this;
        }

        /**
         * Construye la fachada.
         *
         * @return instancia configurada
         * @throws CsvException si falta un parser, un formateador o un valor
         *                      por defecto válido
         */
        public CsvLib build() {
            if (defaultParserId == null) {
                throw new CsvException("Falta elegir el parser por defecto");
            }
            if (defaultFormatterId == null) {
                throw new CsvException("Falta elegir el formateador por defecto");
            }
            return new CsvLib(this);
        }

        private static String requireId(String id, String role) {
            if (id == null || id.isBlank()) {
                throw new CsvException("El id del " + role + " no puede estar vacío");
            }
            return id;
        }
    }
}
