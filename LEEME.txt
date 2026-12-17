# EcoDisco · Implementación manual en Java

Esta edición trabaja con archivos locales y no necesita dependencias de terceros. Descomprime el ZIP en una carpeta independiente. Usa JDK 17 o superior y deja 1 GB libre para las pruebas.

## Inicio rápido
1. Para compilar abre COMPILAR.bat. Para usar el ejecutable incluido abre INICIAR.bat.
2. Elige 4 hilos, Cargar datos y 2 524 608 registros. Recargar reemplaza los cambios de la copia de trabajo. Nunca combines el directorio repositorio con otra edición.
3. En Mediciones busca Todas las estaciones por Fecha con 01/03/2013. Aparecen 1 664 coincidencias.
4. Indexar reconstruye 48 índices. Compactar retira las 70 303 bajas, libera 1 195 151 bytes y vuelve a indexar. La misma consulta debe conservar su total.
5. En Actividad, Min:seg mide tiempo desde el inicio de la sesión. Rendimiento lee los gráficos de resultados.
6. Para probar los cambios, agrega una lectura de Dongsi, 01/03/2017, 8 h, PM10 y 12,5. Edita el valor, da de baja la lectura y compacta de nuevo.

## Límites de la consigna
El código usa Java y necesita la JVM. Fuera de la interfaz, los únicos imports explícitos son java.io.File y java.io.RandomAccessFile, en Disco.java. Deben estar permitidas las operaciones básicas de disco y las primitivas de ejecución de hilos. Si se prohíbe incluso java.io, esta edición no satisface esa interpretación literal.

- Disco.java usa File para nombres, directorios, bloqueo por archivo y publicación por renombrado. RandomAccessFile abre, lee, escribe y posiciona el cursor. La aplicación implementa los búferes, la codificación de enteros por desplazamientos, lectura de líneas, copia y comparación byte a byte.
- Texto.java separa las 18 columnas de los CSV PRSA, convierte números a escala entera y valida el calendario. Solo admite el formato de estos archivos, sin comas internas ni campos multilínea.
- Cola.java usa un arreglo circular propio. Thread, synchronized, wait, notifyAll y join permiten coordinar a los trabajadores. No usa colecciones concurrentes, semáforos de biblioteca ni ejecutores.
- Motor.java e Indice.java implementan INDEX, PACK, búsqueda binaria, ordenamiento por mezcla y fusión externa de bloques. La información numérica se guarda en caracteres ASCII. Cada índice registra clave y posición.
- EcoDisco.java coordina la publicación. Con el bloqueo adquirido, guarda el puntero previo como ANTERIOR antes de renombrar el nuevo. No es una transacción de base de datos. Una interrupción forzada puede dejar ocupado.lock. Solo si todos los procesos de esta copia están cerrados, retira ese archivo de bloqueo para volver a abrirla.
- PanelEco.java y Graficos.java emplean Swing, AWT e ImageIO para interfaz y gráficos.
- Medir.java usa System.nanoTime(). Graficos.java calcula la mediana, aceleración y eficiencia manualmente. No se emplean API de administración de CPU ni de memoria. Los resultados del informe anterior corresponden a otra versión.

## Reproducción y auditoría
PRUEBAS.bat ejecuta pruebas en un directorio temporal. MEDIR.bat realiza 36 ensayos, guarda 108 mediciones de fase y sus gráficos en mediciones. El directorio resultados contiene la corrida de referencia de esta edición. Para cada repetición se suman los tiempos de copia y reconstrucción antes de hallar la mediana del ciclo completo.

Comandos desde la raíz:

    javac --release 17 -encoding UTF-8 -d clases src/*.java
    jar --create --file EcoDisco.jar --main-class EcoDisco -C clases .
    java -Xmx256m -cp EcoDisco.jar Pruebas
    java -Xmx256m -jar EcoDisco.jar
    jdeps --list-deps EcoDisco.jar

La última orden debe listar solo java.base y java.desktop. Las herramientas del JDK para compilar o inspeccionar el JAR no participan en los algoritmos.

## Datos
Chen, S. (2017). Beijing Multi-Site Air Quality. UCI Machine Learning Repository.
https://doi.org/10.24432/C5RK5G
Licencia de los datos CC BY 4.0 https://creativecommons.org/licenses/by/4.0/
Se incluyen los 12 CSV originales. La carga convierte seis campos de contaminantes por fila y marca las ausencias NA.
