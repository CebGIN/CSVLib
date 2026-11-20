import csvlib.CsvLib;
import csvlib.model.CsvTable;
import csvlib.parse.DelimitedCsvParser;
import csvlib.spi.CsvParser;

import java.nio.file.Path;
import java.util.List;

/**
 * Autorverificación mínima de la librería. No usa JUnit ni dependencias
 * externas: compila y se ejecuta con JDK 17.
 */
public final class SelfTest {

    private static int checks;

    private SelfTest() {
    }

    public static void main(String[] args) {
        CsvParser parser = new DelimitedCsvParser("test", ',');
        List<List<String>> parsed = parser.parse("nombre,nota\n\"Pérez, Ana\",10\n");
        check(parsed.size() == 2 && parsed.get(1).get(0).equals("Pérez, Ana"),
                "el parser debe devolver dos registros y conservar la coma entrecomillada");

        CsvLib base = CsvLib.bare();
        CsvTable table = base.load(Path.of("demo", "datos.csv"));
        check(table.rowCount() == 4 && table.columnCount() == 3,
                "la carga debe producir 4 filas y 3 columnas");

        CsvTable edited = table.copy();
        edited.removeRow(0);
        check(edited.rowCount() == 3 && edited.getCell(0, 0).equals("Bruno"),
                "removeRow debe quitar la fila indicada y desplazar las siguientes");

        edited.removeColumn("ciudad");
        check(edited.columnCount() == 2 && edited.indexOfColumn("ciudad").isEmpty(),
                "removeColumn debe quitar encabezado y celdas de la columna");

        Path roundTripPath = Path.of("build", "selftest-roundtrip.csv");
        base.write(table, roundTripPath);
        CsvTable roundTrip = base.load(roundTripPath);
        check(roundTrip.equals(table)
                        && base.toCsv(table).contains("\"Gómez, Diego\""),
                "CsvWriter debe escribir y permitir releer la tabla sin perder datos");

        CsvLib extended = CsvLib.standard();
        CsvTable transformed = extended.load(Path.of("demo", "datos.csv"));
        check(transformed.containsColumn("categoria"),
                "el transformador descubierto por ServiceLoader debe agregar la columna");

        int categoryColumn = transformed.indexOfColumn("categoria").orElseThrow();
        check(transformed.getCell(0, categoryColumn).equals("ADULTO"),
                "el transformador debe calcular la categoría de la primera fila");

        check(extended.render(transformed, "box").startsWith("╔"),
                "el formateador de la extensión debe producir el borde superior");

        System.out.println("SelfTest OK: " + checks + " aserciones.");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError("Fallo en la aserción " + checks + ": " + message);
        }
    }
}
