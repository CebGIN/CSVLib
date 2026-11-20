package demo.extensions;

import csvlib.model.CsvTable;
import csvlib.spi.TableFormatter;

import java.util.List;
import java.util.Objects;

/**
 * Extensión de ejemplo: formateador con bordes dobles.
 *
 * <p>Demuestra que la presentación final es reemplazable sin tocar
 * {@code AlignedTableFormatter}. Se registra en
 * {@code META-INF/services/csvlib.spi.TableFormatter} y se selecciona con el
 * identificador {@code "box"}.</p>
 */
public final class BoxTableFormatter implements TableFormatter {

    @Override
    public String id() {
        return "box";
    }

    @Override
    public String format(CsvTable table) {
        Objects.requireNonNull(table, "table");
        if (table.columnCount() == 0) {
            return "(tabla vacía)";
        }

        int[] widths = new int[table.columnCount()];
        for (int column = 0; column < table.columnCount(); column++) {
            widths[column] = display(table.headers().get(column)).length();
            for (int row = 0; row < table.rowCount(); row++) {
                widths[column] = Math.max(
                        widths[column],
                        display(table.getCell(row, column)).length());
            }
        }

        StringBuilder out = new StringBuilder();
        appendBorder(out, widths, '╔', '╦', '╗');
        appendRow(out, table.headers().stream().map(BoxTableFormatter::display).toList(), widths);
        appendBorder(out, widths, '╠', '╬', '╣');
        for (int row = 0; row < table.rowCount(); row++) {
            appendRow(out, table.row(row).stream().map(BoxTableFormatter::display).toList(), widths);
        }
        appendBorder(out, widths, '╚', '╩', '╝');
        out.setLength(out.length() - 1);
        return out.toString();
    }

    private static String display(String value) {
        return value
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "\\n")
                .replace("\t", "    ");
    }

    private static void appendBorder(
            StringBuilder out, int[] widths, char left, char junction, char right) {
        out.append(left);
        for (int column = 0; column < widths.length; column++) {
            out.append("═".repeat(widths[column] + 2));
            out.append(column == widths.length - 1 ? right : junction);
        }
        out.append('\n');
    }

    private static void appendRow(StringBuilder out, List<String> cells, int[] widths) {
        for (int column = 0; column < widths.length; column++) {
            String cell = cells.get(column);
            out.append("║ ").append(cell)
                    .append(" ".repeat(widths[column] - cell.length()))
                    .append(' ');
        }
        out.append("║\n");
    }
}
