// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/ui/DataEntryActivity.kt
package com.example.dataentry.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.dataentry.R
import com.example.dataentry.model.DataSource
import com.example.dataentry.model.Entry
import com.example.dataentry.net.ApiClient
import com.example.dataentry.net.ApiException
import kotlinx.coroutines.launch

/** One screen for both backends; the DataSource extra picks MongoDB or Postgres. */
class DataEntryActivity : BaseActivity(), EntryAdapter.Listener {

    private lateinit var source: DataSource
    private val rows = mutableListOf<Entry>()
    private lateinit var adapter: EntryAdapter
    private lateinit var list: RecyclerView
    private lateinit var errorBox: TextView
    private lateinit var emptyView: TextView
    private lateinit var saveAllBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_data_entry)

        source = intent.getStringExtra(EXTRA_SOURCE)?.let(DataSource::valueOf) ?: DataSource.MONGO
        title = "${source.title} data entry"
        findViewById<TextView>(R.id.title).text = source.title

        list = findViewById(R.id.entryList)
        errorBox = findViewById(R.id.errorBox)
        emptyView = findViewById(R.id.emptyView)
        saveAllBtn = findViewById(R.id.saveAllBtn)

        adapter = EntryAdapter(rows, this)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        findViewById<View>(R.id.addRowBtn).setOnClickListener { addRow() }
        saveAllBtn.setOnClickListener { saveAll() }

        load()
    }

    /** Lets BaseActivity's menu ignore taps on the screen that is already open. */
    override fun screenKey(): String = "DataEntryActivity:${source.name}"

    // ---------- loading ----------

    private fun load() {
        lifecycleScope.launch {
            try {
                val result = ApiClient.list(this@DataEntryActivity, source)
                rows.clear()
                rows.addAll(result)
                adapter.notifyDataSetChanged()
                refreshChrome()
            } catch (e: ApiException) {
                if (e.isUnauthorized) goToLogin() else showError("Failed to load")
            }
        }
    }

    // ---------- adding / saving / deleting ----------

    private fun addRow() {
        rows.add(Entry())
        adapter.notifyItemInserted(rows.size - 1)
        list.scrollToPosition(rows.size - 1)
        list.post {
            val vh = list.findViewHolderForAdapterPosition(rows.size - 1)
            (vh as? EntryAdapter.Holder)?.focusFirst()
        }
        refreshChrome()
    }

    private fun saveAll() {
        rows.filter { it.dirty }.forEach(::saveRow)
    }

    private fun saveRow(row: Entry) {
        if (row !in rows || !row.dirty || row.saving) return
        if (!row.hasRequired()) {
            showError("field_a and field_b are required to save")
            return
        }

        row.saving = true
        clearError()
        val a = row.fieldA
        val b = row.fieldB
        val c = row.fieldC

        lifecycleScope.launch {
            try {
                val id = ApiClient.save(this@DataEntryActivity, source, row.id, a, b, c)
                row.id = id
                // stays dirty if the user kept typing while the request was running
                row.dirty = !(a == row.fieldA && b == row.fieldB && c == row.fieldC)
                val pos = rows.indexOf(row)
                if (pos >= 0) notifyRowChanged(pos)
                refreshChrome()
            } catch (e: ApiException) {
                if (e.isUnauthorized) goToLogin() else showError(e.message ?: "Save failed")
            } finally {
                row.saving = false
            }
        }
    }

    private fun deleteRow(row: Entry) {
        val id = row.id
        if (id == null) {
            removeLocally(row)
            return
        }
        lifecycleScope.launch {
            try {
                ApiClient.delete(this@DataEntryActivity, source, id)
                removeLocally(row)
            } catch (e: ApiException) {
                if (e.isUnauthorized) goToLogin() else showError("Delete failed")
            }
        }
    }

    private fun removeLocally(row: Entry) {
        val pos = rows.indexOf(row)
        if (pos < 0) return
        rows.removeAt(pos)
        adapter.notifyItemRemoved(pos)
        adapter.notifyItemRangeChanged(pos, rows.size - pos) // refresh row numbers
        refreshChrome()
    }

    /** Rebinding while the user is typing would fight the keyboard, so rebind the focused row in place. */
    private fun notifyRowChanged(pos: Int) {
        val vh = list.findViewHolderForAdapterPosition(pos) as? EntryAdapter.Holder
        if (vh != null && vh.itemView.hasFocus()) vh.bind(rows[pos], pos)
        else adapter.notifyItemChanged(pos)
    }

    // ---------- EntryAdapter.Listener ----------

    override fun onEdited(entry: Entry) = refreshChrome()
    override fun onRowLeft(entry: Entry) = saveRow(entry)
    override fun onDelete(entry: Entry) = deleteRow(entry)

    // ---------- small UI helpers ----------

    private fun refreshChrome() {
        saveAllBtn.isEnabled = rows.any { it.dirty }
        emptyView.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showError(msg: String) {
        errorBox.text = msg
        errorBox.visibility = View.VISIBLE
    }

    private fun clearError() {
        errorBox.visibility = View.GONE
    }

    companion object {
        const val EXTRA_SOURCE = "source"
    }
}
