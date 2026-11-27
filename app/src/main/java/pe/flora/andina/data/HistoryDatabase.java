package pe.flora.andina.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import pe.flora.andina.util.AppConstants;

/** SQLite local. Conserva el formato del historial para no complicar las pantallas. */
public final class HistoryDatabase extends SQLiteOpenHelper {
    public HistoryDatabase(Context context) {
        super(context.getApplicationContext(), "flora.db", null, 1);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE consultas (posicion INTEGER PRIMARY KEY, id TEXT, fecha INTEGER, planta TEXT, datos TEXT NOT NULL)");
        db.execSQL("CREATE TABLE importacion (nombre TEXT PRIMARY KEY)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Agregar aquí ALTER TABLE cuando se publique una nueva versión del esquema.
        throw new IllegalStateException("Falta definir la actualización de la base de datos");
    }

    public synchronized void importPrevious(SharedPreferences prefs) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try (Cursor marker = db.rawQuery("SELECT nombre FROM importacion WHERE nombre = ?", new String[]{"preferencias_v1"})) {
            if (!marker.moveToFirst()) {
                JSONArray rows = new JSONArray(prefs.getString(AppConstants.HISTORY_KEY, "[]"));
                insertRows(db, rows);
                db.execSQL("INSERT INTO importacion(nombre) VALUES (?)", new Object[]{"preferencias_v1"});
            }
            db.setTransactionSuccessful();
        } catch (JSONException e) {
            throw new IllegalStateException("No se pudo importar el historial anterior; se conserva el respaldo", e);
        } finally {
            db.endTransaction();
        }
        // No se borra el JSON anterior ni las fotos: se conservan como respaldo.
    }

    public synchronized JSONArray readRows() {
        JSONArray rows = new JSONArray();
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT datos FROM consultas ORDER BY posicion", null)) {
            while (cursor.moveToNext()) rows.put(new JSONObject(cursor.getString(0)));
        } catch (JSONException e) {
            throw new IllegalStateException("Registro de historial inválido", e);
        }
        return rows;
    }

    public synchronized boolean saveRows(JSONArray rows) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("consultas", null, null);
            insertRows(db, rows);
            db.setTransactionSuccessful();
            return true;
        } catch (RuntimeException | JSONException e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    private void insertRows(SQLiteDatabase db, JSONArray rows) throws JSONException {
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            ContentValues values = new ContentValues();
            values.put("posicion", i);
            values.put("id", row.optString("id"));
            values.put("fecha", row.optLong("date"));
            values.put("planta", row.optString("plant"));
            values.put("datos", row.toString());
            db.insertOrThrow("consultas", null, values);
        }
    }
}
