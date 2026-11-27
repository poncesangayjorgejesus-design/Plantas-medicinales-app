"""Prepara train/val/test desde el ZIP exportado por Flora Andina.

Ejemplos:
    python modelo/preparar_dataset.py flora_andina_ejemplos.zip
    python modelo/preparar_dataset.py carpeta_muestras --min-por-clase 12

No entrena por sí mismo; rechaza clases con muy pocas fotografías reales.
"""
import argparse
import random
import shutil
import zipfile
from pathlib import Path

EXT = {".jpg", ".jpeg", ".png"}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("entrada", type=Path, help="ZIP exportado desde la app o carpeta con muestras/<especie>")
    parser.add_argument("--salida", type=Path, default=Path(__file__).parent / "dataset")
    parser.add_argument("--min-por-clase", type=int, default=12)
    parser.add_argument("--semilla", type=int, default=42)
    args = parser.parse_args()
    if args.min_por_clase < 5:
        parser.error("--min-por-clase no puede ser inferior a 5")
    rng = random.Random(args.semilla)
    entries = {}
    if args.entrada.is_file():
        with zipfile.ZipFile(args.entrada) as z:
            for meta in z.infolist():
                name = Path(meta.filename)
                if (meta.is_dir() or len(name.parts) != 3 or name.parts[0] != "muestras"
                        or name.suffix.lower() not in EXT):
                    continue
                specie = name.parts[1]
                if (specie in ("", ".", "..") or "\\" in specie or ":" in specie
                        or "\n" in specie or "\r" in specie):
                    continue
                entries.setdefault(specie, []).append(("zip", meta.filename))
    elif args.entrada.is_dir():
        folder = args.entrada / "muestras" if (args.entrada / "muestras").is_dir() else args.entrada
        for species in folder.iterdir():
            if species.is_dir():
                entries[species.name] = [("file", p) for p in species.iterdir()
                                          if p.suffix.lower() in EXT and p.is_file()]
    else:
        parser.error("No se encontró la entrada")
    if "__otras__" not in entries or len(entries) < 3:
        parser.error("Registra al menos dos plantas y la clase __otras__ (fotos de otras especies)")
    for label, images in sorted(entries.items()):
        if len(images) < args.min_por_clase:
            parser.error(f"{label}: faltan imágenes ({len(images)} de {args.min_por_clase})")
    # Cada sesión de fotos debe ser diversa: evitar decenas de tomas casi idénticas.
    if args.salida.exists() and any(args.salida.iterdir()):
        parser.error(f"La carpeta {args.salida} ya contiene datos. Usa una carpeta vacía")
    zipfile_handle = zipfile.ZipFile(args.entrada) if args.entrada.is_file() else None
    try:
        for species, images in sorted(entries.items()):
            rng.shuffle(images)
            n = len(images)
            n_test = max(1, round(n * 0.15))
            n_val = max(1, round(n * 0.15))
            n_train = n - n_val - n_test
            for split, group in (
                ("train", images[:n_train]),
                ("val", images[n_train:n_train+n_val]),
                ("test", images[n_train+n_val:]),
            ):
                dest = args.salida / split / species
                dest.mkdir(parents=True, exist_ok=True)
                for idx, (source_type, source) in enumerate(group):
                    suffix = Path(source).suffix.lower()
                    out = dest / f"{idx:04d}{suffix}"
                    if source_type == "zip":
                        with zipfile_handle.open(source) as inp, out.open("wb") as stream:
                            shutil.copyfileobj(inp, stream)
                    else:
                        shutil.copyfile(source, out)
            print(f"{species}: {n_train} train / {n_val} val / {n_test} test")
        print(f"Dataset creado en {args.salida}")
    finally:
        if zipfile_handle:
            zipfile_handle.close()


if __name__ == "__main__":
    main()
