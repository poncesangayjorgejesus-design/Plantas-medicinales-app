# Flora Andina

Aplicación Android que sugiere qué planta medicinal aparece en una foto. Permite consultar fichas, corregir sugerencias y volver a ver las consultas guardadas.

**Integrantes:** Jorge Jesús Ponce Sangay, Esteban Daniel Gonzalez Reyna y Cristian Romero Zavaleta.  

## Qué puedes hacer en la app

| Pantalla | Funciones |
| --- | --- |
| **Escanear** | Tomar una foto o elegirla de la galería, analizarla y revisar las sugerencias. Puedes confirmar la planta, corregir su nombre o continuar sin confirmar. |
| **Explorar** | Buscar en el catálogo local y abrir fichas con nombre común y científico, distribución, usos tradicionales, precauciones y fuentes. Las fichas admiten lectura en voz alta. |
| **Historial** | Buscar por nombre o filtrar por fecha, ver las plantas más consultadas y eliminar consultas. Cada foto disponible se muestra como miniatura. Tócala o pulsa **Ver foto** para ampliarla y ver el nombre registrado y la fecha y hora del registro. |
| **Ajustes** | Guardar la clave de Pl@ntNet, exportar fotos etiquetadas en ZIP y administrar las muestras y el historial. |

Cada pantalla tiene su propio fondo de hojas. Una capa clara mejora el contraste de los textos. La fecha que aparece al ampliar la foto corresponde al registro de la consulta y puede ser distinta de la fecha de captura.

## Cómo ejecutar el proyecto

**Necesitas** Android Studio, JDK 21 para sincronizar Gradle, Android SDK Platform 35 y un teléfono o emulador con Android 9 o superior (API 28). El proyecto usa Java 17, diseños XML y el gestor Gradle 8.9 incluido.

1. Descomprime el ZIP y abre la carpeta `FloraAndina_Caso06` en Android Studio. Es la carpeta que contiene `settings.gradle` y `app/`.
2. Espera la sincronización de Gradle. La primera vez se requiere Internet para descargar dependencias.
3. Conecta el teléfono con depuración USB o inicia el emulador. Selecciona el dispositivo y pulsa **Run ▶**.
4. Para el análisis en línea, abre **Ajustes**, escribe tu clave de Pl@ntNet y pulsa **Guardar configuración**. Usa tu propia clave y guárdala fuera del repositorio.

## Cómo identificar una planta

1. En **Escanear**, toma una foto o selecciónala de tu galería.
2. Pulsa **Analizar foto**. Cuando uses Pl@ntNet, la app pide permiso antes de enviar la imagen al servicio.
3. Revisa las sugerencias. Si reconoces la especie, pulsa **Es esta planta**. Si conoces un nombre distinto, pulsa **Es otra planta** y escríbelo. Si tienes dudas, pulsa **No estoy seguro**.
4. Abre **Historial** para volver a consultar el registro. Si una sugerencia tiene ficha en el catálogo, puedes abrirla para leer más sobre la planta.

## Cómo se aprovechan las confirmaciones

La app compara la foto nueva con ejemplos confirmados o etiquetados en ese celular. Si los tres ejemplos pertinentes más cercanos coinciden y la especie ya aparece entre los candidatos de Pl@ntNet con al menos 15 % de puntaje, la app puede priorizarla. Las consultas sin confirmar quedan fuera de esa comparación. El porcentaje mostrado corresponde al puntaje original del servicio.

Esta comparación usa rasgos sencillos de la imagen, como el color y la composición. Puede confundirse con fotos de fondos parecidos. Para medir si ayuda, compara el primer resultado con y sin ejemplos confirmados, usando las mismas fotos nuevas y dejándolas fuera del conjunto de ejemplos.

## Fotos de entrenamiento y reconocimiento sin conexión

La opción **Ya sé qué planta es** permite guardar una foto con su etiqueta. Desde **Ajustes** puedes exportar las fotos etiquetadas en ZIP para preparar un modelo en la computadora o en Colab. Esta exportación es independiente del historial. Los ejemplos guardados para exportar se pueden eliminar por separado.

1. Reúne fotos claras y variadas de las plantas elegidas. Agrega también fotos de otras especies en la categoría `__otras__`.
2. Exporta las fotos para separar los ejemplos, entrenar y evaluar el modelo.
3. Coloca `plantas.tflite` y `labels.txt` en `app/src/main/assets/`.
4. Vuelve a instalar la versión compilada, deja vacía la clave de Pl@ntNet y prueba el reconocimiento sin Internet.

## Cómo se guardan los datos

- El historial se guarda en **SQLite** dentro del dispositivo, en `flora.db`. Si existen consultas guardadas con la versión anterior que usaba preferencias, la app las importa al abrirse por primera vez.
- Las fotos del historial se guardan como archivos privados de la aplicación. La clave de Pl@ntNet se guarda en las preferencias del dispositivo.
- Si actualizas una instalación y quieres conservar sus datos, instala encima de la versión anterior con el mismo identificador y la misma firma.

## Dónde está cada parte del proyecto

| Ruta | Contenido |
| --- | --- |
| `app/src/main/java/pe/flora/andina/MainActivity.java` | Navegación y acciones principales. |
| `app/src/main/java/pe/flora/andina/ui/` | Pantallas, fichas, gráficos y visor de fotos. |
| `app/src/main/java/pe/flora/andina/data/` | Catálogo, historial SQLite, fotos y muestras de entrenamiento. |
| `app/src/main/java/pe/flora/andina/recognition/` | Consulta a Pl@ntNet, lectura del modelo local y orden de las sugerencias según los ejemplos confirmados. |
| `app/src/main/res/layout/` | Nueve diseños XML. Abre `activity_main.xml` para Escanear y los archivos `screen_*.xml` para las otras pantallas. |
| `app/src/main/res/drawable-nodpi/` | Las cuatro imágenes de fondo. |
| `app/src/main/assets/catalogo.json` | Fichas y fuentes del catálogo. |
| [`modelo/`](modelo/) | Preparación de fotos, entrenamiento y cuaderno de Colab. |
| [`pruebas/`](pruebas/) | Comprobaciones estáticas del proyecto. |

Para revisar un diseño en Android Studio, abre el XML en **Design** o **Split**. Las fotos guardadas y las sugerencias reales se muestran al ejecutar la aplicación.

**Uso educativo.** La identificación es una sugerencia que puede equivocarse. Valida la especie con una fuente confiable antes de tomar decisiones sobre su consumo o aplicación.
