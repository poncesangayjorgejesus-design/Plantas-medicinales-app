package pe.flora.andina.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import pe.flora.andina.R;

/** Carga layouts XML; no contiene reglas de negocio ni persistencia. */
public final class ScreenUi {
    private final Context context;

    public ScreenUi(Context context) {
        this.context = context;
    }

    public View inflate(int resource, ViewGroup parent) {
        View view = LayoutInflater.from(context).inflate(resource, parent, false);
        parent.addView(view);
        return view;
    }

    public View dialog(int resource) {
        return LayoutInflater.from(context).inflate(resource, null, false);
    }

    public void message(ViewGroup parent, String value) {
        TextView view = new TextView(context, null, 0, R.style.TextBody);
        parent.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        view.setText(value);
    }
}
