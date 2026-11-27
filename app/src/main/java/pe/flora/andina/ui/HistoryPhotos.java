package pe.flora.andina.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import pe.flora.andina.R;
import pe.flora.andina.data.PhotoStore;

public final class HistoryPhotos {
    private final Context context;
    private final PhotoStore photos;

    public HistoryPhotos(Context context, PhotoStore photos) {
        this.context = context;
        this.photos = photos;
    }

    public void show(LinearLayout entry, JSONObject row, String plantName, String date) {
        String id = row.optString("id");
        if (id.isEmpty() || !photos.file(id).isFile()) return;
        String path = photos.file(id).getAbsolutePath();
        Bitmap preview = decode(path, 192);
        if (preview == null) return;

        ImageView thumbnail = entry.findViewById(R.id.history_thumbnail);
        thumbnail.setImageBitmap(preview);
        View.OnClickListener open = v -> openPhoto(path, plantName, date);
        thumbnail.setOnClickListener(open);
        thumbnail.setFocusable(true);
        entry.findViewById(R.id.view_photo).setOnClickListener(open);
        entry.setVisibility(View.VISIBLE);
    }

    private void openPhoto(String path, String plantName, String date) {
        Bitmap photo = decode(path, 1600);
        if (photo == null) {
            Toast.makeText(context, R.string.history_photo_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        ScrollView scroll = new ScrollView(context);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(16 * context.getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding, padding, padding);
        scroll.addView(content);

        ImageView full = new ImageView(context);
        full.setAdjustViewBounds(true);
        full.setScaleType(ImageView.ScaleType.FIT_CENTER);
        full.setContentDescription(context.getString(R.string.history_photo));
        full.setImageBitmap(photo);
        content.addView(full, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);

        TextView details = new TextView(context, null, 0, R.style.TextBody);
        details.setText(context.getString(R.string.history_photo_details, plantName, date));
        content.addView(details, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        new AlertDialog.Builder(context)
                .setTitle(R.string.photo_title)
                .setView(scroll)
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private static Bitmap decode(String path, int maxSide) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        int largest = Math.max(options.outWidth, options.outHeight);
        if (largest <= 0) return null;
        options.inSampleSize = 1;
        while (largest / options.inSampleSize > maxSide) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        options.inPreferredConfig = maxSide <= 192 ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888;
        return BitmapFactory.decodeFile(path, options);
    }
}
