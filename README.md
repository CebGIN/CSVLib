# CSVLib

**English summary:** CSVLib is a dependency-free Java 17 library for loading, editing, transforming and printing CSV tables. It uses `java.util.ServiceLoader` extension points so third parties can add parsers, table transformers and output formatters without modifying or recompiling the library. The repository includes a `CsvLib` facade, a `CsvTable` model, console/CSV writers, a demo, self-tests and build/run scripts for Linux/macOS and Windows.

Librería Java 17 para cargar, editar, transformar e imprimir tablas CSV.
Está diseñada para que terceros agreguen parsers, transformadores o
formateadores **sin modificar ni recompilar el código de la librería**.

Trabajo individual de Programación Orientada a Objetos. La documentación de uso
de la librería está en este README; el diagrama de clases se incluye en
[`docs/`](docs/).

---

## Características

- Carga de archivos CSV UTF-8 a un objeto `CsvTable`.
- Representación por defecto de todas las celdas como `String`.
- Parser con soporte de comillas dobles, comas internas, comillas escapadas
  (`""`) y saltos de línea dentro de campos.
- Operaciones para agregar y quitar filas y columnas.
- Impresión alineada en consola.
- Escritura de tablas a CSV: archivo UTF-8, `Writer` o `String`.
- Punto de extensión real basado en `java.util.ServiceLoader`:
  - nuevos parsers;
  - transformadores de la tabla;
  - formateadores de salida.
- Sin dependencias externas, sin Maven ni Gradle.

## Requisitos

- JDK 17 (`javac` y `java` en el `PATH`).
- Linux/macOS: bash.
- Windows: CMD o PowerShell. Los scripts `.bat` incluidos son equivalentes a
  los `.sh`; también puede usarse WSL con un JDK 17 de Linux.

## Compilación y ejecución

Desde la raíz del repositorio.

Linux/macOS/WSL:

```bash
./build.sh       # compila librería, demo y SelfTest en build/
./run-demo.sh    # compila y ejecuta la demostración
./run-tests.sh   # compila y ejecuta SelfTest
```

Windows (CMD):

```bat
build.bat
run-demo.bat
run-tests.bat
```

En PowerShell, invoque `.\build.bat`, `.\run-demo.bat` y `.\run-tests.bat`.
`build.bat` compila la librería, la demo y `SelfTest`; los otros dos compilan y
ejecutan la demo y las pruebas, respectivamente.

Ambos conjuntos de scripts no usan gestores de dependencias: invocan
`javac --release 17` y dejan las clases en:

```text
build/classes        # csvlib (librería)
build/demo-classes   # demo + extensiones + META-INF/services
build/test-classes   # SelfTest
```

## Estructura del repositorio

```text
CSVLib/
├── build.sh
├── build.bat
├── run-demo.sh
├── run-demo.bat
├── run-tests.sh
├── run-tests.bat
├── src/
│   ├── main/java/csvlib/
│   │   ├── CsvLib.java                 # fachada
│   │   ├── CsvException.java
│   │   ├── CsvFormatException.java
│   │   ├── model/CsvTable.java         # modelo de tabla
│   │   ├── io/                         # CsvReader/CsvWriter y sus implementaciones
│   │   ├── parse/                      # DelimitedCsvParser
│   │   ├── format/                     # AlignedTableFormatter
│   │   ├── spi/                        # contratos de extensión
│   │   └── extension/                  # ServiceLoaderExtensionProvider
│   └── test/java/SelfTest.java
├── demo/
│   ├── datos.csv
│   ├── datos-punto-y-coma.csv
│   ├── src/demo/Demo.java
│   ├── src/demo/extensions/            # extensiones fuera de csvlib
│   └── resources/META-INF/services/    # registro ServiceLoader
└── docs/
    ├── diagrama-clases.drawio
    └── diagrama-clases.svg
```

## Uso básico

### 1. Cargar un CSV

```java
import csvlib.CsvLib;
import csvlib.model.CsvTable;

import java.nio.file.Path;

CsvLib lib = CsvLib.bare();                 // sin extensiones
CsvTable table = lib.load(Path.of("demo/datos.csv"));

System.out.println(table.rowCount());       // 4
System.out.println(table.columnCount());    // 3
System.out.println(table.headers());        // [nombre, edad, ciudad]
System.out.println(table.getCell(0, 0));    // Ana
```

El primer registro del archivo se interpreta como encabezado. Si una fila
tiene menos celdas que columnas, se completa con cadenas vacías; si tiene más,
se lanza `CsvException` para no perder información en silencio.

### 2. Agregar y quitar filas o columnas

```java
CsvTable editada = table.copy();            // copia independiente
editada.removeRow(2);                       // quita la tercera fila
editada.removeColumn("ciudad");

editada.addColumn("pais",
        java.util.List.of("Uruguay", "Uruguay", "Uruguay"));
editada.addRow(java.util.List.of("Dora", "41", "Uruguay"));

lib.print(editada);
```

API de edición:

| Método | Efecto |
| --- | --- |
| `addRow(List<String>)` / `addRow(String...)` | agrega una fila al final |
| `removeRow(int)` | quita una fila y devuelve su contenido |
| `addColumn(String, List<String>)` | agrega una columna al final |
| `removeColumn(int)` / `removeColumn(String)` | quita una columna |
| `getCell(int, int)` / `setCell(int, int, String)` | lee o modifica una celda |
| `indexOfColumn(String)` / `containsColumn(String)` | busca una columna |
| `copy()` | copia profunda e independiente |

### 3. Imprimir

```java
lib.print(table);                 // formateador por defecto: aligned
lib.print(table, "box");          // formateador de la extensión de demo
String texto = lib.render(table);
```

Salida del formateador alineado:

```text
+--------------+------+------------------------+
| nombre       | edad | ciudad                 |
+--------------+------+------------------------+
| Ana          | 28   | Montevideo             |
| Bruno        | 34   | Salto                  |
| Carla        | 17   | Paysandú               |
| Gómez, Diego | 45   | Colonia del Sacramento |
+--------------+------+------------------------+
```

### 4. Escribir un CSV

```java
import java.nio.file.Path;

lib.write(table, Path.of("salida.csv"));
String csv = lib.toCsv(table);
```

`write` guarda en UTF-8, crea los directorios intermedios si hacen falta y
reemplaza el archivo si ya existe. `toCsv` devuelve el texto sin salto de línea
final. Los campos se entrecomillan cuando contienen el delimitador, comillas o
saltos de línea:

```text
nombre,edad,ciudad
Ana,28,Montevideo
"Gómez, Diego",45,Colonia del Sacramento
```

El escritor por defecto usa coma. Para cambiar el delimitador se puede inyectar
otro `CsvWriter` en el builder:

```java
CsvLib lib = CsvLib.builder()
        .addParser(new DelimitedCsvParser("comma", ','))
        .addFormatter(new AlignedTableFormatter())
        .writer(new DefaultCsvWriter(';'))
        .defaultParser("comma")
        .defaultFormatter("aligned")
        .build();
```

El escritor no se descubre por `ServiceLoader`: se inyecta con
`CsvLib.Builder.writer(...)`. Así se puede cambiar el delimitador, el fin de
línea o la política de escape sin tocar `CsvLib`.

### 5. Elegir configuración

| Fábrica | Contenido |
| --- | --- |
| `CsvLib.bare()` | parser de comas + formateador alineado, sin extensiones |
| `CsvLib.standard()` | lo anterior + todo lo descubierto por `ServiceLoader` |
| `CsvLib.standard(provider)` | lo anterior, con un `ExtensionProvider` explícito |
| `CsvLib.builder()` | configuración manual avanzada |

La configuración base usa los identificadores reservados `comma` (parser) y
`aligned` (formateador).

---

## Cómo extender sin alterar el código base

### El mecanismo en una frase

La librería declara contratos pequeños en `csvlib.spi`; una extensión los
implementa en **otro paquete**, se registra en
`META-INF/services/<nombre-completo-del-contrato>` y `CsvLib.standard()` la
descubre con `ServiceLoader`. No se edita ningún archivo de `src/main/java`.

Los tres contratos son independientes:

| Contrato | Archivo de servicio | Método principal |
| --- | --- | --- |
| `csvlib.spi.CsvParser` | `META-INF/services/csvlib.spi.CsvParser` | `parse(String)` |
| `csvlib.spi.TableTransformer` | `META-INF/services/csvlib.spi.TableTransformer` | `transform(CsvTable)` |
| `csvlib.spi.TableFormatter` | `META-INF/services/csvlib.spi.TableFormatter` | `format(CsvTable)` |

### Paso a paso: agregar un transformador

Supongamos que queremos recortar los espacios de todas las celdas. Creamos una
clase **fuera** de `csvlib`, por ejemplo en `com.ejemplo`:

```java
package com.ejemplo;

import csvlib.model.CsvTable;
import csvlib.spi.TableTransformer;

public final class RecortarEspaciosTransformer implements TableTransformer {

    @Override
    public String id() {
        return "recortar";
    }

    @Override
    public int order() {
        return 5;                       // menor valor = antes
    }

    @Override
    public CsvTable transform(CsvTable table) {
        for (int row = 0; row < table.rowCount(); row++) {
            for (int column = 0; column < table.columnCount(); column++) {
                table.setCell(row, column,
                        table.getCell(row, column).trim());
            }
        }
        return table;
    }
}
```

1. Compilar la extensión contra la librería ya compilada:

```bash
mkdir -p mi-extension/classes
javac --release 17 -cp build/classes \
      -d mi-extension/classes \
      com/ejemplo/RecortarEspaciosTransformer.java
```

En Windows (CMD):

```bat
mkdir mi-extension\classes
javac --release 17 -cp build\classes -d mi-extension\classes com\ejemplo\RecortarEspaciosTransformer.java
```

2. Crear el archivo de registro. El **nombre del archivo** es el contrato y el
   **contenido** es la clase implementadora:

```bash
mkdir -p mi-extension/classes/META-INF/services
printf '%s\n' 'com.ejemplo.RecortarEspaciosTransformer' \
  > mi-extension/classes/META-INF/services/csvlib.spi.TableTransformer
```

En Windows (CMD):

```bat
mkdir mi-extension\classes\META-INF\services
echo com.ejemplo.RecortarEspaciosTransformer> mi-extension\classes\META-INF\services\csvlib.spi.TableTransformer
```

3. Usarla desde una aplicación normal:

```java
import csvlib.CsvLib;
import csvlib.model.CsvTable;
import java.nio.file.Path;

public class MiApp {
    public static void main(String[] args) {
        CsvLib lib = CsvLib.standard();          // descubre la extensión
        CsvTable table = lib.load(Path.of("demo/datos.csv"));
        lib.print(table);                         // celdas ya recortadas
    }
}
```

```bash
javac --release 17 -cp "build/classes:mi-extension/classes" \
      -d mi-app/classes MiApp.java
java -cp "build/classes:mi-extension/classes:mi-app/classes" MiApp
```

En Windows (CMD):

```bat
javac --release 17 -cp "build\classes;mi-extension\classes" -d mi-app\classes MiApp.java
java -cp "build\classes;mi-extension\classes;mi-app\classes" MiApp
```

El transformador se aplica automáticamente a **todas** las cargas de esa
instancia, en orden ascendente de `order()`.

### Paso a paso: agregar un formateador

```java
package com.ejemplo;

import csvlib.model.CsvTable;
import csvlib.spi.TableFormatter;

public final class MiFormateador implements TableFormatter {

    @Override
    public String id() {
        return "mi-formato";
    }

    @Override
    public String format(CsvTable table) {
        return "Tabla con " + table.rowCount() + " filas y "
                + table.columnCount() + " columnas";
    }
}
```

Registro:

```bash
printf '%s\n' 'com.ejemplo.MiFormateador' \
  > mi-extension/classes/META-INF/services/csvlib.spi.TableFormatter
```

Uso:

```java
CsvLib lib = CsvLib.standard();
CsvTable table = lib.load(Path.of("demo/datos.csv"));
lib.print(table, "mi-formato");       // se elige por id
System.out.println(lib.formatterIds());
```

El formateador por defecto sigue siendo `aligned`; el nuevo se selecciona
explícitamente. Esto evita que una extensión cambie la salida de programas que
no la conocen.

### Paso a paso: agregar un parser

Un parser debe devolver registros; el primer registro será el encabezado. Este
ejemplo acepta punto y coma:

```java
package com.ejemplo;

import csvlib.parse.DelimitedCsvParser;

public final class ParserPuntoYComa extends DelimitedCsvParser {
    public ParserPuntoYComa() {
        super("punto-y-coma", ';');
    }
}
```

También puede implementarse `CsvParser` desde cero. Registro:

```bash
printf '%s\n' 'com.ejemplo.ParserPuntoYComa' \
  > mi-extension/classes/META-INF/services/csvlib.spi.CsvParser
```

Uso:

```java
CsvTable table = lib.load(Path.of("datos.csv"), "punto-y-coma");
```

### Varias extensiones a la vez

Cada interfaz tiene su propio archivo de servicio, con una clase por línea:

```text
mi-extension/classes/META-INF/services/csvlib.spi.CsvParser
mi-extension/classes/META-INF/services/csvlib.spi.TableTransformer
mi-extension/classes/META-INF/services/csvlib.spi.TableFormatter
```

`CsvLib.standard()` descubre los tres tipos. El ejemplo completo y ejecutable
está en `demo/src/demo/extensions/` y su registro en
`demo/resources/META-INF/services/`.

### Empaquetar en JAR

```bash
jar --create --file csvlib.jar -C build/classes .
jar --create --file mi-extension.jar -C mi-extension/classes .
java -cp "csvlib.jar:mi-extension.jar:mi-app/classes" MiApp
```

El archivo `META-INF/services/...` debe quedar dentro del JAR de la extensión.
Si se usa `jar --create`, se copia junto con las clases.

### Reglas para una extensión

- Implementar solo el contrato que se necesita; no hay una interfaz “Dios”.
- Elegir un `id()` único. `comma` y `aligned` están reservados por la base.
- No devolver `null` desde `transform` ni `format`.
- Un transformador puede mutar la tabla recibida: la librería le entrega una
  copia defensiva.
- Respetar el contrato de `CsvParser`: registros no nulos, campos no nulos y
  sin recortar espacios automáticamente.
- No hace falta recompilar `csvlib`; sí compilar la extensión contra sus
  clases o su JAR.
- Si `ServiceLoader` no encuentra la extensión, revisar que el directorio que
  contiene `META-INF/services/` esté en el classpath.

### Configuración manual (sin ServiceLoader)

Para controlar exactamente qué se registra:

```java
import csvlib.CsvLib;
import csvlib.format.AlignedTableFormatter;
import csvlib.parse.DelimitedCsvParser;

CsvLib lib = CsvLib.builder()
        .addParser(new DelimitedCsvParser("comma", ','))
        .addFormatter(new AlignedTableFormatter())
        .addTransformer(new com.ejemplo.RecortarEspaciosTransformer())
        .defaultParser("comma")
        .defaultFormatter("aligned")
        .build();
```

---

## Demostración incluida

`./run-demo.sh` (o `run-demo.bat` en Windows) muestra cinco escenas:

1. carga e impresión con la librería base;
2. edición de filas y columnas;
3. transformador `age-category` descubierto por `ServiceLoader`, que agrega la
   columna `categoria`;
4. parser `semicolon` y formateador `box`, ambos aportados por extensiones;
5. escritura de la tabla transformada en `build/salida-demo.csv`.

Las tres extensiones de ejemplo viven en `demo/src/demo/extensions/`, es decir,
fuera del paquete `csvlib`.

## Pruebas

`SelfTest` contiene ocho aserciones sin JUnit:

1. el parser devuelve dos registros y conserva la coma entrecomillada;
2. la carga produce 4 filas y 3 columnas;
3. `removeRow` quita la fila y desplaza las siguientes;
4. `removeColumn` quita encabezado y celdas;
5. el `CsvWriter` permite escribir y releer la tabla sin perder datos;
6. el transformador descubierto agrega `categoria`;
7. calcula `ADULTO` para la primera fila;
8. el formateador `box` produce el borde superior.

Ejecución:

```bash
./run-tests.sh
# SelfTest OK: 8 aserciones.
```

En Windows (CMD):

```bat
run-tests.bat
```

## Diseño y documentación

Diagrama de clases de la librería:

- Diagrama editable: [`docs/diagrama-clases.drawio`](docs/diagrama-clases.drawio)
- Diagrama exportado: [`docs/diagrama-clases.svg`](docs/diagrama-clases.svg)

Resumen de la arquitectura:

- `CsvLib` es una fachada que orquesta; no parsea, no imprime y no serializa.
- `CsvTable` es el modelo mutable de filas y columnas.
- `CsvReader` y `CsvWriter` abstraen la lectura y la escritura.
- `CsvParser` abstrae la sintaxis.
- `TableTransformer` forma una cadena de transformaciones.
- `TableFormatter` abstrae la presentación.
- `ExtensionProvider` abstrae el descubrimiento; la implementación incluida
  usa `ServiceLoader`.

Patrones de diseño, según la clasificación vista en clase:

- **Creacionales:** Factory Method (`ReaderFactory`) y Builder
  (`CsvLib.Builder`).
- **Estructural:** Facade (`CsvLib`).
- **De comportamiento:** Strategy (`CsvParser`, `TableFormatter`) y Chain of
  Responsibility en su variante pipeline (`TableTransformer`).

`ServiceLoader`/SPI y la inyección de dependencias son mecanismos de soporte
para la extensibilidad y la inversión de dependencias; no se cuentan como
patrones adicionales de la lista.

## Limitaciones conocidas

- Una sola fila de encabezado; no hay detección automática de tipos.
- La tabla se carga completa en memoria (no es streaming).
- La escritura reemplaza el archivo completo; no hay edición in-place.
- Los nombres de columna se buscan con coincidencia exacta.
- No se soportan comentarios ni configuraciones regionales de separador
  decimal; eso puede agregarse como extensión.
