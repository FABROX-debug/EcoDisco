# EcoDisco

Aplicación de escritorio en Java para consultar y compactar mediciones históricas de calidad del aire de 12 estaciones de Beijing. Trabaja con archivos binarios en disco y distribuye el procesamiento entre hilos mediante una cola circular propia.

**Programación Concurrente y Paralela · UNMSM · Grupo 3**

## Inicio rápido

Necesitas un JDK 17 o superior con entorno gráfico y aproximadamente 1 GB libre para ejecutar los experimentos. El proyecto incluye los CSV y funciona sin conexión a Internet ni dependencias externas.

En Windows, abre `INICIAR.bat`. Para reconstruir el ejecutable desde el código fuente, ejecuta primero `COMPILAR.bat`.

Desde una terminal situada en la raíz del proyecto también puedes ejecutar:

```sh
java -Xmx256m -jar EcoDisco.jar
```

## Demostración

1. Selecciona **4 hilos** y pulsa **Cargar datos**. Elige **2 524 608 registros**. Esta acción sustituye la copia de trabajo y conserva los CSV originales.
2. En **Mediciones**, selecciona **Todas las estaciones**, **Fecha** y `01/03/2013`. Pulsa **Buscar**. La consulta devuelve 1 664 coincidencias, con 20 resultados por página.
3. Abre **Estaciones** y revisa los archivos. El conjunto inicial contiene 2 454 305 lecturas activas y 70 303 campos sin medición marcados como bajas.
4. Pulsa **Indexar** para reconstruir los índices. Luego pulsa **Compactar** y confirma. Se liberan 1 195 151 bytes y quedan cero bajas pendientes.
5. Repite la búsqueda. El total debe seguir siendo 1 664. **Actividad** muestra los tiempos de tu sesión y **Rendimiento** presenta los experimentos de referencia.

Para practicar altas, usa **Nueva lectura**. Selecciona una fila para editarla o darla de baja. Tras compactar, vuelve a consultar las posiciones físicas.

## Cómo funciona

- [Cola.java](src/Cola.java) coordina un productor y varios consumidores con un anillo de cuatro posiciones, `synchronized`, `wait()` y `notifyAll()`. Cada tarea procesa una estación.
- [Motor.java](src/Motor.java) almacena registros de longitud variable y gestiona INDEX y PACK. Cada archivo tiene índices por fecha, hora, contaminante y concentración.
- [Indice.java](src/Indice.java) ordena bloques de 32 768 entradas, mezcla los tramos en disco y usa búsqueda binaria para localizar coincidencias.
- [EcoDisco.java](src/EcoDisco.java) publica la nueva versión después de reconstruir los índices. [PanelEco.java](src/PanelEco.java) implementa la interfaz Swing.

## Compilación y pruebas

Desde la raíz del proyecto, con el JDK en el PATH:

```sh
javac --release 17 -encoding UTF-8 -d clases src/*.java
jar --create --file EcoDisco.jar --main-class EcoDisco -C clases .
java -Xmx256m -cp EcoDisco.jar Pruebas
```

En Windows también puedes usar `PRUEBAS.bat`. Las pruebas usan un directorio temporal y verifican la integridad de los 48 índices, el resultado de las búsquedas, las actualizaciones y el manejo de errores.

## Rendimiento

Ejecuta `MEDIR.bat` o los siguientes comandos para repetir los experimentos. Los archivos nuevos se escriben en `mediciones/`. Los resultados de referencia están en [resultados/](resultados/).

```sh
java -Xmx256m -cp EcoDisco.jar Medir
java -cp EcoDisco.jar Graficos
```

Medianas de tres ejecuciones en milisegundos con 2 524 608 registros, Ryzen 7 5700X, Windows 11 Pro y Java 21.

| Hilos | INDEX | PACK (copia) | PACK con reindexación |
| ---: | ---: | ---: | ---: |
| 1 | 1 249,404 | 449,505 | 1 640,356 |
| 2 | 837,481 | 303,711 | 1 102,967 |
| 4 | 434,382 | 175,830 | 629,210 |
| 8 | 331,077 | 117,810 | 441,709 |

![Tiempo y aceleración de INDEX y PACK](resultados/grafico-2524608.png)

El ciclo completo suma la copia y la reconstrucción dentro de cada repetición antes de calcular la mediana. Los tiempos varían con el equipo y la caché del sistema operativo.

## Datos y licencia

Chen, S. (2017). [Beijing Multi-Site Air Quality](https://doi.org/10.24432/C5RK5G). UCI Machine Learning Repository. Datos bajo [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

Se incluyen los doce CSV originales de marzo de 2013 a febrero de 2017. Al cargar, EcoDisco convierte cada fila horaria en seis registros de contaminantes. Los valores `NA` se marcan como bajas para la demostración. Las mediciones originales permanecen en [datos/](datos/).
