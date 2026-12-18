// viewsAndroidJava/app/src/main/java/com/example/dataentry/ui/DataEntryActivity.java
package com.example.dataentry.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.dataentry.R;
import com.example.dataentry.model.DataSource;
import com.example.dataentry.model.Entry;
import com.example.dataentry.net.ApiClient;
import java.util.ArrayList;
import java.util.List;

/** One screen for both backends; the DataSource extra picks MongoDB or Postgres. */
public class DataEntryActivity extends BaseActivity implements EntryAdapter.Listener {
    public static final String EXTRA_SOURCE = "source";

    private DataSource source;
    private final List<Entry> rows = new ArrayList<>();
    private EntryAdapter adapter;
    private RecyclerView list;
    private TextView errorBox;
    private TextView emptyView;
    private Button saveAllBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_data_entry);

        String name = getIntent().getStringExtra(EXTRA_SOURCE);
        source = name == null ? DataSource.MONGO : DataSource.valueOf(name);
        setTitle(source.title + " data entry");
        ((TextView) findViewById(R.id.title)).setText(source.title);

        list = findViewById(R.id.entryList);
        errorBox = findViewById(R.id.errorBox);
        emptyView = findViewById(R.id.emptyView);
        saveAllBtn = findViewById(R.id.saveAllBtn);

        adapter = new EntryAdapter(rows, this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.addRowBtn).setOnClickListener(v -> addRow());
        saveAllBtn.setOnClickListener(v -> saveAll());

        load();
    }

    /** Lets BaseActivity's menu ignore taps on the screen that is already open. */
    @Override
    protected String screenKey() {
        return "DataEntryActivity:" + source.name();
    }

    // ---------- loading ----------

    private void load() {
        ApiClient.list(this, source, new ApiClient.Callback<List<Entry>>() {
            @Override
            public void onSuccess(List<Entry> result) {
                rows.clear();
                rows.addAll(result);
                adapter.notifyDataSetChanged();
                refreshChrome();
            }

            @Override
            public void onError(ApiClient.ApiException e) {
                if (e.isUnauthorized()) goToLogin();
                else showError("Failed to load");
            }
        });
    }

    // ---------- adding / saving / deleting ----------

    private void addRow() {
        rows.add(new Entry());
        adapter.notifyItemInserted(rows.size() - 1);
        list.scrollToPosition(rows.size() - 1);
        list.post(() -> {
            RecyclerView.ViewHolder vh = list.findViewHolderForAdapterPosition(rows.size() - 1);
            if (vh instanceof EntryAdapter.Holder) ((EntryAdapter.Holder) vh).focusFirst();
        });
        refreshChrome();
    }

    private void saveAll() {
        for (Entry e : new ArrayList<>(rows)) if (e.dirty) saveRow(e);
    }

    private void saveRow(Entry row) {
        if (!rows.contains(row) || !row.dirty || row.saving) return;
        if (!row.hasRequired()) {
            showError("field_a and field_b are required to save");
            return;
        }

        row.saving = true;
        clearError();
        final String a = row.fieldA, b = row.fieldB, c = row.fieldC;

        ApiClient.save(this, source, row.id, a, b, c, new ApiClient.Callback<String>() {
            @Override
            public void onSuccess(String id) {
                row.saving = false;
                row.id = id;
                // stays dirty if the user kept typing while the request was running
                row.dirty = !(a.equals(row.fieldA) && b.equals(row.fieldB) && c.equals(row.fieldC));
                int pos = rows.indexOf(row);
                if (pos >= 0) notifyRowChanged(pos);
                refreshChrome();
            }

            @Override
            public void onError(ApiClient.ApiException e) {
                row.saving = false;
                if (e.isUnauthorized()) goToLogin();
                else showError(e.getMessage());
            }
        });
    }

    private void deleteRow(Entry row) {
        if (row.id == null) {
            removeLocally(row);
            return;
        }
        ApiClient.delete(this, source, row.id, new ApiClient.Callback<Void>() {
            @Override public void onSuccess(Void r) { removeLocally(row); }

            @Override
            public void onError(ApiClient.ApiException e) {
                if (e.isUnauthorized()) goToLogin();
                else showError("Delete failed");
            }
        });
    }

    private void removeLocally(Entry row) {
        int pos = rows.indexOf(row);
        if (pos < 0) return;
        rows.remove(pos);
        adapter.notifyItemRemoved(pos);
        adapter.notifyItemRangeChanged(pos, rows.size() - pos); // refresh row numbers
        refreshChrome();
    }

    /** Rebinding while the user is typing would fight the keyboard, so skip the row that has focus. */
    private void notifyRowChanged(int pos) {
        RecyclerView.ViewHolder vh = list.findViewHolderForAdapterPosition(pos);
        if (vh != null && vh.itemView.hasFocus()) {
            ((EntryAdapter.Holder) vh).bind(rows.get(pos), pos);
        } else {
            adapter.notifyItemChanged(pos);
        }
    }

    // ---------- EntryAdapter.Listener ----------

    @Override public void onEdited(Entry entry) { refreshChrome(); }
    @Override public void onRowLeft(Entry entry) { saveRow(entry); }
    @Override public void onDelete(Entry entry) { deleteRow(entry); }

    // ---------- small UI helpers ----------

    private void refreshChrome() {
        boolean anyDirty = false;
        for (Entry e : rows) if (e.dirty) { anyDirty = true; break; }
        saveAllBtn.setEnabled(anyDirty);
        emptyView.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showError(String msg) {
        errorBox.setText(msg);
        errorBox.setVisibility(View.VISIBLE);
    }

    private void clearError() {
        errorBox.setVisibility(View.GONE);
    }
}