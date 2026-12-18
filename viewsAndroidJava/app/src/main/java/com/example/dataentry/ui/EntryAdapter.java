// viewsAndroidJava/app/src/main/java/com/example/dataentry/ui/EntryAdapter.java
package com.example.dataentry.ui;

import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dataentry.R;
import com.example.dataentry.model.Entry;
import java.util.List;

/** Renders each Entry as a small card of three editable fields. */
public class EntryAdapter extends RecyclerView.Adapter<EntryAdapter.Holder> {

    public interface Listener {
        void onEdited(Entry entry);   // text changed, row is now dirty
        void onRowLeft(Entry entry);  // focus left the row: auto-save
        void onDelete(Entry entry);
    }

    private final List<Entry> rows;
    private final Listener listener;

    public EntryAdapter(List<Entry> rows, Listener listener) {
        this.rows = rows;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_entry, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(rows.get(position), position);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    class Holder extends RecyclerView.ViewHolder {
        final View root;
        final TextView meta;
        final EditText[] cells = new EditText[3];
        final Button delete;
        Entry entry;
        boolean binding;

        Holder(View v) {
            super(v);
            root = v.findViewById(R.id.rowRoot);
            meta = v.findViewById(R.id.rowMeta);
            cells[0] = v.findViewById(R.id.fieldA);
            cells[1] = v.findViewById(R.id.fieldB);
            cells[2] = v.findViewById(R.id.fieldC);
            delete = v.findViewById(R.id.deleteBtn);

            for (int i = 0; i < cells.length; i++) {
                final int idx = i;
                cells[i].addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                    @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}

                    @Override
                    public void afterTextChanged(Editable s) {
                        if (binding || entry == null) return;
                        String text = s.toString();
                        if (idx == 0) entry.fieldA = text;
                        else if (idx == 1) entry.fieldB = text;
                        else entry.fieldC = text;
                        entry.dirty = true;
                        root.setBackgroundColor(Color.parseColor("#F5F5F5"));
                        listener.onEdited(entry);
                    }
                });
                // Save once focus has left every cell of this row (mirrors the web "blur saves").
                cells[i].setOnFocusChangeListener((view, hasFocus) -> {
                    if (hasFocus) return;
                    itemView.post(() -> {
                        if (entry != null && !itemView.hasFocus()) listener.onRowLeft(entry);
                    });
                });
            }
            delete.setOnClickListener(view -> {
                if (entry != null) listener.onDelete(entry);
            });
        }

        void bind(Entry e, int position) {
            binding = true;
            entry = e;
            String id = e.id == null ? "unsaved" : e.id.substring(0, Math.min(8, e.id.length()));
            meta.setText((position + 1) + " · " + id);
            setIfDifferent(cells[0], e.fieldA);
            setIfDifferent(cells[1], e.fieldB);
            setIfDifferent(cells[2], e.fieldC);
            root.setBackgroundColor(e.dirty ? Color.parseColor("#F5F5F5") : Color.TRANSPARENT);
            binding = false;
        }

        private void setIfDifferent(EditText et, String value) {
            if (!et.getText().toString().equals(value)) et.setText(value);
        }

        void focusFirst() {
            cells[0].requestFocus();
        }
    }
}
