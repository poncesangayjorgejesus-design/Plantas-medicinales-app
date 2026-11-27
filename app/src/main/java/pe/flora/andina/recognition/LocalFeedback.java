package pe.flora.andina.recognition;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import pe.flora.andina.data.PhotoStore;
import pe.flora.andina.model.PlantMatch;
import pe.flora.andina.model.RecognitionResult;
import pe.flora.andina.util.TextNormalizer;

/** Reordena candidatos de la API si tres fotos confirmadas y parecidas coinciden. */
final class LocalFeedback {
    private static final int SIDE = 12;
    private record Neighbor(String plant, String common, double distance) {}

    static RecognitionResult rerank(
            Bitmap photo, RecognitionResult answer, JSONArray history, PhotoStore photos) {
        if (answer.matches().size() < 2) return answer;
        int[] query = pixels(photo);
        List<Neighbor> neighbors = new ArrayList<>();
        Set<Integer> distinct = new HashSet<>();
        for (int i = 0; i < history.length(); i++) {
            JSONObject row = history.optJSONObject(i);
            if (row == null || row.optString("plant").isBlank()) continue;
            if (!row.optBoolean("user_confirmed")
                    && !"Etiqueta manual (no IA)".equals(row.optString("engine"))) continue;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            String path = photos.file(row.optString("id")).getAbsolutePath();
            BitmapFactory.decodeFile(path, options);
            int largest = Math.max(options.outWidth, options.outHeight);
            if (largest <= 0) continue;
            options.inJustDecodeBounds = false;
            options.inSampleSize = 1;
            while (largest / options.inSampleSize > 128) options.inSampleSize *= 2;
            Bitmap example = BitmapFactory.decodeFile(path, options);
            if (example == null) continue;
            try {
                int[] sample = pixels(example);
                double distance = distance(query, sample);
                if (distance <= 0.18 && distinct.add(Arrays.hashCode(sample)))
                    neighbors.add(new Neighbor(row.optString("plant"), row.optString("common"), distance));
            } finally {
                example.recycle();
            }
        }
        if (neighbors.size() < 3) return answer;
        neighbors.sort(Comparator.comparingDouble(Neighbor::distance));
        List<PlantMatch> ranked = new ArrayList<>(answer.matches());
        for (int i = 0; i < ranked.size(); i++) {
            PlantMatch candidate = ranked.get(i);
            if (candidate.score() < 0.15f) continue;
            if (matches(candidate, neighbors.get(0)) && matches(candidate, neighbors.get(1))
                    && matches(candidate, neighbors.get(2))) {
                if (i == 0) return answer;
                ranked.remove(i);
                ranked.add(0, candidate);
                return new RecognitionResult(ranked, answer.engine() + " · ordenado con ejemplos locales");
            }
        }
        return answer;
    }

    private static boolean matches(PlantMatch match, Neighbor label) {
        String scientific = key(match.scientific());
        String common = key(match.common());
        String plant = key(label.plant());
        String other = key(label.common());
        return (!scientific.isEmpty() && (scientific.equals(plant) || scientific.equals(other)))
                || (!common.isEmpty() && (common.equals(plant) || common.equals(other)));
    }

    private static String key(String name) {
        return TextNormalizer.normalize(name).replaceFirst("^nombre cientifico:\\s*", "");
    }

    private static int[] pixels(Bitmap source) {
        Bitmap small = Bitmap.createScaledBitmap(source, SIDE, SIDE, true);
        int[] pixels = new int[SIDE * SIDE];
        try {
            small.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE);
            return pixels;
        } finally {
            if (small != source) small.recycle();
        }
    }

    private static double distance(int[] a, int[] b) {
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            for (int shift = 0; shift <= 16; shift += 8) {
                double diff = ((a[i] >> shift & 255) - (b[i] >> shift & 255)) / 255.0;
                sum += diff * diff;
            }
        }
        return Math.sqrt(sum / (a.length * 3));
    }
}
