package demo;

import csvlib.CsvLib;
import csvlib.model.CsvTable;

import java.nio.file.Path;
import java.util.List;

/**
 * Demostración ejecutable de la librería.
 *
 * <p>Muestra la línea base sin extensiones, las operaciones de edición y el
 * efecto de tres extensiones descubiertas por {@code ServiceLoader}: un parser
 * de punto y coma, un transformador que agrega una columna y un formateador
 * con bordes dobles.</p>
 */
public final class Demo {

    private Demo() {
    }

    public static void main(String[] args) {
        Path commaFile = Path.of("demo", "datos.csv");
        Path semicolonFile = Path.of("demo", "datos-punto-y-coma.csv");

        System.out.println("=== 1) Librería base: carga e impresión ===");
        CsvLib base = CsvLib.bare();
        CsvTable baseTable = base.load(commaFile);
        base.print(baseTable);

        System.out.println();
        System.out.println("=== 2) Edición: quitar fila, quitar columna y agregar ===");
        CsvTable edited = baseTable.copy();
        edited.removeRow(2);
        edited.removeColumn("ciudad");
        edited.addColumn("pais", List.of("Uruguay", "Uruguay", "Uruguay"));
        edited.addRow(List.of("Dora", "41", "Uruguay"));
        base.print(edited);

        System.out.println();
        System.out.println("=== 3) Transformador descubierto por ServiceLoader ===");
        CsvLib extended = CsvLib.standard();
        CsvTable transformed = extended.load(commaFile);
        extended.print(transformed);

        System.out.println();
        System.out.println("=== 4) Parser y formateador aportados por extensiones ===");
        CsvTable semicolonTable = extended.load(semicolonFile, "semicolon");
        extended.print(semicolonTable, "box");

        System.out.println();
        System.out.println("=== 5) Escritura CSV ===");
        Path output = Path.of("build", "salida-demo.csv");
        extended.write(transformed, output);
        System.out.println("Archivo escrito: " + output.toAbsolutePath());
        System.out.println(extended.toCsv(transformed));

        System.out.println();
        System.out.println("Parsers disponibles: " + extended.parserIds());
        System.out.println("Formateadores disponibles: " + extended.formatterIds());
        System.out.println("Transformadores aplicados: "
                + extended.transformers().stream().map(t -> t.id()).toList());
    }
}
