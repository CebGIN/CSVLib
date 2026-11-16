package csvlib.model;

import csvlib.CsvException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Tabla CSV en memoria: una lista de nombres de columna y filas de celdas
 * {@link String}.
 *
 * <p>La clase es mutable a propósito, porque la consigna pide agregar y quitar
 * filas o columnas sobre el objeto creado. Toda fila se normaliza a la
 * cantidad de columnas vigente: si llega más corta se completa con cadenas
 * vacías; si llega más larga se rechaza para no perder datos en silencio.</p>
 *
 * <p>Las vistas devueltas por {@link #headers()} y {@link #rows()} son copias
 * inmutables. Esto evita que código externo modifique la tabla sin pasar por
 * sus métodos y mantiene las invariantes de tamaño.</p>
 */
public final class CsvTable {

    private final List<String> headers;
    private final List<List<String>> rows;

    /**
     * Construye una tabla. El primer registro del CSV se pasa como
     * {@code headers} y el resto como {@code rows}.
     *
     * @param headers nombres de columna; no puede ser {@code null}
     * @param rows    filas; si es {@code null} se interpreta como vacío
     * @throws CsvException si una fila tiene más celdas que columnas
     */
    public CsvTable(List<String> headers, List<List<String>> rows) {
        if (headers == null) {
            throw new CsvException("La lista de encabezados no puede ser null");
        }
        List<String> headerCopy = new ArrayList<>(headers.size());
        for (String header : headers) {
            headerCopy.add(header == null ? "" : header);
        }
        this.headers = headerCopy;
        this.rows = new ArrayList<>();
        if (rows != null) {
            for (List<String> row : rows) {
                this.rows.add(normalizeRow(row, headerCopy.size()));
            }
        }
    }

    private static List<String> normalizeRow(List<String> row, int columnCount) {
        if (row == null) {
            throw new CsvException("Una fila no puede ser null");
        }
        if (row.size() > columnCount) {
            throw new CsvException(
                    "La fila tiene " + row.size() + " celdas pero la tabla tiene "
                            + columnCount + " columnas");
        }
        List<String> copy = new ArrayList<>(columnCount);
        for (int i = 0; i < columnCount; i++) {
            String value = i < row.size() ? row.get(i) : "";
            copy.add(value == null ? "" : value);
        }
        return copy;
    }

    /**
     * @return cantidad de columnas
     */
    public int columnCount() {
        return headers.size();
    }

    /**
     * @return cantidad de filas de datos (sin contar el encabezado)
     */
    public int rowCount() {
        return rows.size();
    }

    /**
     * @return {@code true} si no hay filas de datos
     */
    public boolean isEmpty() {
        return rows.isEmpty();
    }

    /**
     * @return copia inmutable de los nombres de columna
     */
    public List<String> headers() {
        return List.copyOf(headers);
    }

    /**
     * @return copia inmutable de todas las filas
     */
    public List<List<String>> rows() {
        List<List<String>> copy = new ArrayList<>(rows.size());
        for (List<String> row : rows) {
            copy.add(List.copyOf(row));
        }
        return Collections.unmodifiableList(copy);
    }

    /**
     * Obtiene una fila completa.
     *
     * @param rowIndex índice base cero
     * @return copia inmutable de la fila
     * @throws IndexOutOfBoundsException si el índice no existe
     */
    public List<String> row(int rowIndex) {
        return List.copyOf(rows.get(rowIndex));
    }

    /**
     * Obtiene una celda.
     *
     * @param rowIndex    índice de fila base cero
     * @param columnIndex índice de columna base cero
     * @return valor de la celda, nunca {@code null}
     */
    public String getCell(int rowIndex, int columnIndex) {
        return rows.get(rowIndex).get(columnIndex);
    }

    /**
     * Reemplaza el valor de una celda.
     *
     * @param rowIndex    índice de fila base cero
     * @param columnIndex índice de columna base cero
     * @param value       nuevo valor; {@code null} se convierte en cadena vacía
     */
    public void setCell(int rowIndex, int columnIndex, String value) {
        rows.get(rowIndex).set(columnIndex, value == null ? "" : value);
    }

    /**
     * Busca una columna por nombre.
     *
     * @param name nombre exacto, con distinción de mayúsculas
     * @return índice de la primera coincidencia, o vacío si no existe
     */
    public OptionalInt indexOfColumn(String name) {
        if (name == null) {
            return OptionalInt.empty();
        }
        for (int i = 0; i < headers.size(); i++) {
            if (headers.get(i).equals(name)) {
                return OptionalInt.of(i);
            }
        }
        return OptionalInt.empty();
    }

    /**
     * @param name nombre exacto de columna
     * @return {@code true} si existe una columna con ese nombre
     */
    public boolean containsColumn(String name) {
        return indexOfColumn(name).isPresent();
    }

    /**
     * Agrega una fila al final.
     *
     * @param values valores de la fila; la cantidad debe coincidir con las columnas
     * @throws CsvException si la cantidad no coincide o la fila es {@code null}
     */
    public void addRow(List<String> values) {
        if (values == null) {
            throw new CsvException("La fila a agregar no puede ser null");
        }
        if (values.size() != columnCount()) {
            throw new CsvException(
                    "La fila debe tener " + columnCount() + " celdas, pero recibió "
                            + values.size());
        }
        rows.add(normalizeRow(values, columnCount()));
    }

    /**
     * Agrega una fila al final.
     *
     * @param values valores de la fila
     * @throws CsvException si la cantidad no coincide con las columnas
     */
    public void addRow(String... values) {
        Objects.requireNonNull(values, "values");
        addRow(Arrays.asList(values));
    }

    /**
     * Quita una fila.
     *
     * @param rowIndex índice base cero
     * @return copia de la fila eliminada
     * @throws IndexOutOfBoundsException si el índice no existe
     */
    public List<String> removeRow(int rowIndex) {
        return List.copyOf(rows.remove(rowIndex));
    }

    /**
     * Agrega una columna al final, con un valor por cada fila existente.
     *
     * @param name   nombre de la nueva columna
     * @param values un valor por fila, en orden
     * @throws CsvException si el nombre es vacío, ya existe o la cantidad de
     *                      valores no coincide con la cantidad de filas
     */
    public void addColumn(String name, List<String> values) {
        if (name == null || name.isBlank()) {
            throw new CsvException("El nombre de la columna no puede estar vacío");
        }
        if (containsColumn(name)) {
            throw new CsvException("Ya existe una columna llamada '" + name + "'");
        }
        if (values == null) {
            throw new CsvException("Los valores de la columna no pueden ser null");
        }
        if (values.size() != rowCount()) {
            throw new CsvException(
                    "La columna debe tener " + rowCount() + " valores, pero recibió "
                            + values.size());
        }
        headers.add(name);
        for (int i = 0; i < rows.size(); i++) {
            String value = values.get(i);
            rows.get(i).add(value == null ? "" : value);
        }
    }

    /**
     * Quita una columna por índice.
     *
     * @param columnIndex índice base cero
     * @return nombre de la columna eliminada
     * @throws IndexOutOfBoundsException si el índice no existe
     */
    public String removeColumn(int columnIndex) {
        String removed = headers.remove(columnIndex);
        for (List<String> row : rows) {
            row.remove(columnIndex);
        }
        return removed;
    }

    /**
     * Quita la primera columna con el nombre indicado.
     *
     * @param name nombre exacto de la columna
     * @return nombre de la columna eliminada
     * @throws CsvException si la columna no existe
     */
    public String removeColumn(String name) {
        OptionalInt index = indexOfColumn(name);
        if (index.isEmpty()) {
            throw new CsvException("No existe la columna '" + name + "'");
        }
        return removeColumn(index.getAsInt());
    }

    /**
     * Crea una copia independiente de la tabla.
     *
     * @return nueva tabla con los mismos datos
     */
    public CsvTable copy() {
        return new CsvTable(headers, rows);
    }

    @Override
    public String toString() {
        return "CsvTable{headers=" + headers + ", rows=" + rows + '}';
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CsvTable)) {
            return false;
        }
        CsvTable that = (CsvTable) other;
        return headers.equals(that.headers) && rows.equals(that.rows);
    }

    @Override
    public int hashCode() {
        return Objects.hash(headers, rows);
    }
}
