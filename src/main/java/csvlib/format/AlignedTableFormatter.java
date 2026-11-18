package csvlib.format;

import csvlib.spi.TableFormatter;
import csvlib.model.CsvTable;

import java.util.Objects;

/**
 * Formateador de texto alineado con bordes ASCII.
 *
 * <p>Calcula el ancho de cada columna a partir del encabezado y de todas las
 * celdas, y dibuja una tabla con {@code +---+}. Los saltos de línea y tabulados
 * dentro de una celda se reemplazan por una representación visible para que no
 * rompan la alineación.</p>
 */
public final class AlignedTableFormatter implements TableFormatter {

    @Override
    public String id() {
        return "aligned";
    }

    @Override
    public String format(CsvTable table) {
        Objects.requireNonNull(table, "table");
        int columnCount = table.columnCount();
        if (columnCount == 0) {
            return "(tabla vacía)";
        }

        int[] widths = new int[columnCount];
        for (int column = 0; column < columnCount; column++) {
            widths[column] = display(table.headers().get(column)).length();
            for (int row = 0; row < table.rowCount(); row++) {
                widths[column] = Math.max(
                        widths[column],
                        display(table.getCell(row, column)).length());
            }
        }

        StringBuilder out = new StringBuilder();
        appendBorder(out, widths);
        appendRow(out, table.headers().stream().map(AlignedTableFormatter::display).toList(), widths);
        appendBorder(out, widths);
        for (int row = 0; row < table.rowCount(); row++) {
            appendRow(out, table.row(row).stream().map(AlignedTableFormatter::display).toList(), widths);
        }
        appendBorder(out, widths);
        out.setLength(out.length() - 1); // Quita el último salto de línea.
        return out.toString();
    }

    private static String display(String value) {
        return value
                .replace("\r\n", "\\n")
                .replace("\n", "\\n")
                .replace("\r", "\\n")
                .replace("\t", "    ");
    }

    private static void appendBorder(StringBuilder out, int[] widths) {
        for (int width : widths) {
            out.append('+').append("-".repeat(width + 2));
        }
        out.append("+\n");
    }

    private static void appendRow(StringBuilder out, java.util.List<String> cells, int[] widths) {
        for (int column = 0; column < widths.length; column++) {
            String cell = cells.get(column);
            out.append("| ").append(cell)
                    .append(" ".repeat(widths[column] - cell.length()))
                    .append(' ');
        }
        out.append("|\n");
    }
}
