package demo.extensions;

import csvlib.model.CsvTable;
import csvlib.spi.TableTransformer;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * Extensión de ejemplo: agrega una columna derivada {@code categoria}.
 *
 * <p>La extensión no conoce el parser ni el formateador; solo recibe una
 * {@link CsvTable} y la modifica. Para valores de edad no numéricos usa
 * {@code DESCONOCIDA} en lugar de fallar, de modo que el resto del archivo
 * siga siendo procesable.</p>
 *
 * <p>Se ejecuta con prioridad 20 y se registra en
 * {@code META-INF/services/csvlib.spi.TableTransformer}.</p>
 */
public final class AgeCategoryTransformer implements TableTransformer {

    @Override
    public String id() {
        return "age-category";
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public CsvTable transform(CsvTable table) {
        OptionalInt ageColumn = table.indexOfColumn("edad");
        if (ageColumn.isEmpty() || table.containsColumn("categoria")) {
            return table;
        }

        int ageIndex = ageColumn.getAsInt();
        List<String> categories = new ArrayList<>(table.rowCount());
        for (int row = 0; row < table.rowCount(); row++) {
            String rawAge = table.getCell(row, ageIndex).trim();
            categories.add(categoryFor(rawAge));
        }

        CsvTable result = table.copy();
        result.addColumn("categoria", categories);
        return result;
    }

    private static String categoryFor(String rawAge) {
        try {
            return Integer.parseInt(rawAge) >= 18 ? "ADULTO" : "MENOR";
        } catch (NumberFormatException exception) {
            return "DESCONOCIDA";
        }
    }
}
