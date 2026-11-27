package pe.flora.andina.data;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import pe.flora.andina.util.TextNormalizer;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Catálogo educativo local y equivalencias botánicas de los identificadores de la API. */
public final class PlantRepository {
    private final JSONArray plants;

    public PlantRepository(Context context) {
        try (InputStream input = context.getAssets().open("catalogo.json");
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            plants = new JSONArray(output.toString("UTF-8"));
        } catch (Exception error) {
            throw new IllegalStateException("Catálogo inválido", error);
        }
    }

    public List<JSONObject> allPlants() { return search(""); }

    public List<JSONObject> search(String query) {
        String normalized = TextNormalizer.normalize(query);
        List<JSONObject> matches = new ArrayList<>();
        for (int i = 0; i < plants.length(); i++) {
            JSONObject plant = plants.optJSONObject(i);
            if (plant == null) continue;
            StringBuilder searchable = new StringBuilder(plant.optString("nombre") + " "
                    + plant.optString("cientifico") + " " + plant.optString("familia"));
            JSONArray aliases = plant.optJSONArray("alias");
            if (aliases != null) for (int j = 0; j < aliases.length(); j++)
                searchable.append(' ').append(aliases.optString(j));
            if (TextNormalizer.normalize(searchable.toString()).contains(normalized))
                matches.add(plant);
        }
        return matches;
    }

    /** Tolera sinónimos, símbolos de híbridos y etiquetas heredadas del JSON anterior. */
    public JSONObject find(String scientific) {
        String sought = scientificKey(scientific);
        if (sought.isEmpty()) return null;
        for (int i = 0; i < plants.length(); i++) {
            JSONObject plant = plants.optJSONObject(i);
            if (plant == null) continue;
            if (scientificKey(plant.optString("cientifico")).equals(sought)) return plant;
            JSONArray aliases = plant.optJSONArray("alias");
            if (aliases == null) continue;
            for (int j = 0; j < aliases.length(); j++) {
                if (scientificKey(aliases.optString(j)).equals(sought)) return plant;
            }
        }
        return null;
    }

    private static String scientificKey(String name) {
        if (name == null) return "";
        String s = name.replaceAll("(?i)^\\s*nombre\\s+cient[ií]fico\\s*:\\s*", "")
                .replace('×','x').trim();
        return TextNormalizer.normalize(s).replaceAll("\\s+", " ");
    }

    public String speciesKey(String scientific) {
        JSONObject plant = find(scientific);
        return plant == null ? scientific.trim() : plant.optString("cientifico");
    }

    public String displayName(JSONObject consultation) {
        JSONObject plant = find(consultation.optString("plant"));
        if (plant != null) return plant.optString("nombre");
        String common = consultation.optString("common");
        return common.isBlank() ? consultation.optString("plant") : common;
    }
}
