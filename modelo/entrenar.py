"""Entrena MobileNetV2 con fotos reales, evalúa y exporta TensorFlow Lite.

Ejemplo:
    pip install -r modelo/requirements.txt
    python modelo/entrenar.py modelo/dataset --epochs 20

No confundir confianza del modelo con validación botánica o seguridad para consumo.
"""
import argparse
import csv
import json
import shutil
from pathlib import Path

import numpy as np
import tensorflow as tf

SIZE = (224, 224)
SEED = 42


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("dataset", type=Path, help="Carpeta con train, val y test")
    parser.add_argument("--epochs", type=int, default=20)
    parser.add_argument("--batch-size", type=int, default=16)
    args = parser.parse_args()
    if args.epochs <= 0 or args.batch_size <= 0:
        parser.error("epochs y batch-size deben ser positivos")
    tf.keras.utils.set_random_seed(SEED)
    train_folder = args.dataset / "train"
    if not train_folder.is_dir():
        parser.error("Primero prepara un dataset con modelo/preparar_dataset.py")
    labels = sorted(p.name for p in train_folder.iterdir() if p.is_dir())
    if len(labels) < 3 or "__otras__" not in labels:
        parser.error("Se necesitan dos especies y la clase __otras__")
    datasets = {}
    counts = {}
    for split in ("train", "val", "test"):
        folder = args.dataset / split
        if not folder.is_dir() or sorted(p.name for p in folder.iterdir() if p.is_dir()) != labels:
            parser.error(f"{split} debe tener las mismas especies que train")
        counts[split] = {label: len([f for f in (folder / label).iterdir()
                                     if f.suffix.lower() in {".jpg", ".jpeg", ".png"}])
                         for label in labels}
        if any(v < 1 for v in counts[split].values()):
            parser.error(f"{split} tiene alguna especie sin fotografías")
        datasets[split] = tf.keras.utils.image_dataset_from_directory(
            folder, class_names=labels, image_size=SIZE,
            batch_size=args.batch_size, shuffle=split == "train", seed=SEED,
        ).prefetch(tf.data.AUTOTUNE)

    base = tf.keras.applications.MobileNetV2(
        input_shape=(224, 224, 3), include_top=False, weights="imagenet")
    base.trainable = False
    inputs = tf.keras.Input(shape=(224, 224, 3), name="imagen_rgb_0_255")
    x = tf.keras.layers.RandomFlip("horizontal")(inputs)
    x = tf.keras.layers.RandomRotation(0.06)(x)
    x = tf.keras.layers.RandomZoom(0.10)(x)
    x = tf.keras.layers.Rescaling(1 / 127.5, offset=-1)(x)
    x = base(x, training=False)
    x = tf.keras.layers.GlobalAveragePooling2D()(x)
    x = tf.keras.layers.Dropout(0.25)(x)
    outputs = tf.keras.layers.Dense(len(labels), activation="softmax")(x)
    model = tf.keras.Model(inputs, outputs)
    model.compile(optimizer=tf.keras.optimizers.Adam(learning_rate=0.0007),
                  loss="sparse_categorical_crossentropy", metrics=["accuracy"])
    model.fit(datasets["train"], validation_data=datasets["val"], epochs=args.epochs,
              callbacks=[tf.keras.callbacks.EarlyStopping(
                  monitor="val_loss", patience=5, restore_best_weights=True)])
    metrics = model.evaluate(datasets["test"], return_dict=True, verbose=0)
    print("Prueba Keras:", metrics)

    out = Path(__file__).resolve().parent
    saved_model = out / "saved_model"
    if saved_model.exists():
        shutil.rmtree(saved_model)
    model.export(str(saved_model))
    converter = tf.lite.TFLiteConverter.from_saved_model(str(saved_model))
    converted = converter.convert()
    interpreter = tf.lite.Interpreter(model_content=converted)
    interpreter.allocate_tensors()
    inp = interpreter.get_input_details()[0]
    op = interpreter.get_output_details()[0]
    if tuple(inp["shape"]) != (1, 224, 224, 3) or inp["dtype"] != np.float32:
        raise RuntimeError("Entrada TFLite incompatible con la app (se requiere float32 224x224x3)")
    if tuple(op["shape"]) != (1, len(labels)) or op["dtype"] != np.float32:
        raise RuntimeError("Salida TFLite incompatible con labels.txt")
    confusion = np.zeros((len(labels), len(labels)), dtype=int)
    uncertain = 0
    for images, real in datasets["test"]:
        for image, label in zip(images.numpy(), real.numpy()):
            interpreter.set_tensor(inp["index"], image[None].astype(np.float32))
            interpreter.invoke()
            scores = interpreter.get_tensor(op["index"])[0]
            guess = int(np.argmax(scores))
            confusion[int(label), guess] += 1
            uncertain += int(guess == labels.index("__otras__") or scores[guess] < 0.55)
    accuracy = float(confusion.trace() / confusion.sum())
    print("Exactitud TFLite en test:", round(accuracy, 4))
    print("Matriz de confusión (filas reales, columnas predichas):\n", confusion)
    print("Casos inciertos/rechazados:", uncertain)
    report = {
        "clases": labels, "imagenes_por_particion": counts,
        "evaluacion_keras": {k: float(v) for k, v in metrics.items()},
        "accuracy_tflite": accuracy, "inciertos_o_rechazados": uncertain,
        "observacion": "Evaluación académica; se requieren fotografías independientes y revisión humana"
    }
    (out / "evaluacion.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf8")
    with (out / "confusion.csv").open("w", newline="", encoding="utf8") as file:
        writer = csv.writer(file)
        writer.writerow(["real/predicha", *labels])
        for i, label in enumerate(labels):
            writer.writerow([label, *confusion[i].tolist()])
    assets = out.parent / "app" / "src" / "main" / "assets"
    assets.mkdir(parents=True, exist_ok=True)
    (assets / "plantas.tflite").write_bytes(converted)
    (assets / "labels.txt").write_text("\n".join(labels) + "\n", encoding="utf8")
    print("Modelo guardado en:", assets)
    print("IMPORTANTE: La exactitud registrada no demuestra seguridad para consumo.")


if __name__ == "__main__":
    main()
