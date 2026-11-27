# Entrenamiento real con TensorFlow Lite para Flora Andina

## 1. Coleccionar datos auténticos

En **Escanear → Guardar foto etiquetada para entrenar** selecciona la especie que realmente aparece. La opción **Otra planta / no identificada** es esencial para que el modelo tenga ejemplos negativos (carpeta `__otras__`). Identifica las especies con ayuda humana: el modelo aprenderá cualquier error en las etiquetas.

No basta fotografiar veinte veces la misma hoja desde un solo ángulo. Fotografía ejemplares distintos, distintos ambientes, luz, fondos, orientaciones y diferentes partes de la planta. Para una demostración técnica mínima, el script exige **12 imágenes por clase** y al menos dos especies más `__otras__`; para una evaluación seria se necesitan muchos más ejemplos. El mínimo técnico no garantiza precisión.

El botón **Exportar fotos etiquetadas (.zip)** produce:

```
muestras/
  Matricaria chamomilla/
    10000.jpg
  Mentha × piperita/
    20000.jpg
  __otras__/
    30000.jpg
```

Puede haber más especies y fotografías. Evita fotografías de personas, matrículas o información privada en el fondo.

## 2. Entrenar en Google Colab o computadora

Con **Python 3.11 o 3.12**, crea un entorno virtual (recomendado). El archivo `modelo/requirements.txt` contiene las dependencias. En Google Colab puedes subir el ZIP exportado y la carpeta `modelo/`; instala las dependencias si es necesario.

Desde la raíz del proyecto:

```bash
python -m pip install -r modelo/requirements.txt
python modelo/preparar_dataset.py flora_andina_ejemplos.zip
python modelo/entrenar.py modelo/dataset --epochs 20
```

El segundo comando crea un conjunto `train` (~70%), `val` (~15%) y `test` (~15%) para **cada clase**. Es importante que los ejemplares de una misma planta no aparezcan tanto en entrenamiento como en prueba: separar fotos del mismo ejemplar manualmente en carpetas de sesión para evitar fuga de datos. El script divide por foto, no por ejemplar, por lo que esta comprobación sigue siendo responsabilidad del equipo.

El tercer comando usa **MobileNetV2 preentrenado**, reentrena una capa clasificadora con tus imágenes, evalúa un conjunto de prueba y genera:

- `app/src/main/assets/plantas.tflite` — modelo TFLite real entrenado.
- `app/src/main/assets/labels.txt` — etiquetas en el orden del modelo.
- `modelo/evaluacion.json` — exactitud del conjunto de prueba y recuentos.
- `modelo/confusion.csv` — matriz de confusión.

**No cambies el orden de `labels.txt`**: debe ser exactamente el del modelo. No uses imágenes copiadas entre `train` y `test`, y no consideres la confianza numérica una probabilidad clínica o una autorización de uso medicinal.

## 3. Integrar en Android

Sin ninguna clave configurada en Ajustes, la app carga `plantas.tflite` y `labels.txt`. Realiza inferencia local sin enviar imágenes a Pl@ntNet. Con una clave configurada se usa Pl@ntNet por defecto (y se solicita permiso antes de subir la imagen).

Para demostrar que se entrenó la IA al profesor, incluye una captura de `evaluacion.json`, la matriz de confusión y varias predicciones sobre fotografías que nunca estuvieron en el entrenamiento. Si no obtienes una precisión aceptable, añade más fotos reales y repite el proceso.

## 4. Limitaciones

El usuario puede etiquetar imágenes dentro de la app, pero **no se realiza entrenamiento continuo dentro de Android**. Hacerlo exigiría otra implementación específica, controles de calidad y un modelo apto para actualizarse en el dispositivo. Esta versión cumple la infraestructura de entrenamiento reproducible una vez reunidas fotografías auténticas, pero no presupone que ya se haya entrenado.

### Opción guiada con Colab

Abre el cuaderno `modelo/ENTRENAR_EN_COLAB.ipynb` en Google Colab. Sube el ZIP del proyecto y tu ZIP de ejemplos cuando lo solicite; ejecuta las celdas. Colab descargará los recursos entrenados y el informe de evaluación. **No se incluye un modelo ya entrenado** porque todavía no se han aportado fotografías etiquetadas.
