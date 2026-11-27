package pe.flora.andina.data;

import android.content.Context;
import android.graphics.Bitmap;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Fotografías que el usuario etiquetó explícitamente, no resultados autoentrenados. */
public final class LabeledSampleStore {
    private final File directory;

    public LabeledSampleStore(Context context) {
        directory = new File(context.getFilesDir(), "muestras_etiquetadas");
    }

    private static String checkedClass(String label) {
        if (label == null || label.isBlank() || label.contains("/") || label.contains("\\")
                || label.equals(".") || label.equals("..") || label.contains("\n") || label.contains(":") || label.contains("\r"))
            throw new IllegalArgumentException("Etiqueta no válida");
        return label;
    }

    public void save(Bitmap bitmap, String label) throws IOException {
        String name = checkedClass(label);
        File classFolder = new File(directory, name);
        if (!classFolder.isDirectory() && !classFolder.mkdirs())
            throw new IOException("No se pudo crear la carpeta de ejemplos");
        File image = new File(classFolder, UUID.randomUUID().toString() + ".jpg");
        try (FileOutputStream stream = new FileOutputStream(image)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 86, stream))
                throw new IOException("No se pudo guardar la foto");
        } catch (IOException e) {
            image.delete();
            throw e;
        }
    }

    public int count() {
        File[] folders = directory.listFiles();
        if (folders == null) return 0;
        int total = 0;
        for (File folder : folders) {
            if (!folder.isDirectory()) continue;
            File[] photos = folder.listFiles((dir, name) -> name.endsWith(".jpg"));
            if (photos != null) total += photos.length;
        }
        return total;
    }

    public void exportTo(OutputStream target) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(target)) {
            File[] folders = directory.listFiles();
            if (folders == null) throw new IOException("Aún no tienes imágenes etiquetadas");
            for (File folder : folders) {
                if (!folder.isDirectory()) continue;
                String species = checkedClass(folder.getName());
                File[] images = folder.listFiles((dir, name) -> name.endsWith(".jpg"));
                if (images == null) continue;
                for (File file : images) {
                    ZipEntry entry = new ZipEntry("muestras/" + species + "/" + file.getName());
                    zip.putNextEntry(entry);
                    try (FileInputStream input = new FileInputStream(file)) {
                        byte[] bytes = new byte[8192];
                        int n;
                        while ((n = input.read(bytes)) != -1) zip.write(bytes, 0, n);
                    }
                    zip.closeEntry();
                }
            }
        }
    }

    public void clear() {
        File[] folders = directory.listFiles();
        if (folders == null) return;
        for (File folder : folders) {
            File[] images = folder.listFiles();
            if (images != null) for (File image : images) image.delete();
            folder.delete();
        }
    }
}
