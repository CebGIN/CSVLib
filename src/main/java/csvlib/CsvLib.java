package csvlib;

import csvlib.format.AlignedTableFormatter;
import csvlib.io.DefaultCsvReader;
import csvlib.io.ReaderFactory;
import csvlib.parse.DelimitedCsvParser;
import csvlib.spi.CsvParser;
import csvlib.spi.TableFormatter;
import csvlib.spi.TableTransformer;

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

    private CsvLib(Builder builder) {
        this.parsers = Collections.unmodifiableMap(new LinkedHashMap<>(builder.parsers));
        this.formatters = Collections.unmodifiableMap(new LinkedHashMap<>(builder.formatters));
        this.defaultParserId = builder.defaultParserId;
        this.defaultFormatterId = builder.defaultFormatterId;
        this.readerFactory = builder.readerFactory;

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
