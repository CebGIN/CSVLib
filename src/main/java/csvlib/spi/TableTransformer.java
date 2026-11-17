package csvlib.spi;

import csvlib.model.CsvTable;

/**
 * Punto de extensión para transformar la tabla luego de la lectura.
 *
 * <p>La librería aplica todos los transformadores descubiertos en orden
 * ascendente de {@link #order()}. Cada uno recibe una copia defensiva de la
 * tabla producida por el paso anterior, de modo que una extensión no puede
 * alterar por accidente el estado interno de otra.</p>
 *
 * <p><strong>Contrato:</strong> {@link #transform(CsvTable)} no debe devolver
 * {@code null}; puede mutar la tabla recibida y devolverla, o construir una
 * nueva. Si no corresponde aplicar nada, debe devolver la misma tabla.</p>
 */
public interface TableTransformer {

    /**
     * Identificador único del transformador.
     *
     * @return identificador corto y estable
     */
    String id();

    /**
     * Prioridad de ejecución: menor valor se ejecuta antes.
     *
     * @return orden de aplicación; por defecto 100
     */
    default int order() {
        return 100;
    }

    /**
     * Aplica la transformación.
     *
     * @param table copia de la tabla de entrada, nunca {@code null}
     * @return tabla resultante, nunca {@code null}
     */
    CsvTable transform(CsvTable table);
}
