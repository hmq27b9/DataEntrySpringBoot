// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/ui/EntryAdapter.kt
package com.example.dataentry.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.example.dataentry.R
import com.example.dataentry.model.Entry

/** Renders each Entry as a small card of three editable fields. */
class EntryAdapter(
    private val rows: List<Entry>,
    private val listener: Listener,
) : RecyclerView.Adapter<EntryAdapter.Holder>() {

    interface Listener {
        fun onEdited(entry: Entry)  // text changed, row is now dirty
        fun onRowLeft(entry: Entry) // focus left the row: auto-save
        fun onDelete(entry: Entry)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_entry, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) =
        holder.bind(rows[position], position)

    override fun getItemCount(): Int = rows.size

    inner class Holder(v: View) : RecyclerView.ViewHolder(v) {
        private val root: View = v.findViewById(R.id.rowRoot)
        private val meta: TextView = v.findViewById(R.id.rowMeta)
        private val cells: Array<EditText> = arrayOf(
            v.findViewById(R.id.fieldA),
            v.findViewById(R.id.fieldB),
            v.findViewById(R.id.fieldC),
        )
        private val delete: Button = v.findViewById(R.id.deleteBtn)
        private var entry: Entry? = null
        private var binding = false

        init {
            cells.forEachIndexed { idx, cell ->
                cell.doAfterTextChanged { s ->
                    val e = entry
                    if (binding || e == null) return@doAfterTextChanged
                    val text = s?.toString().orEmpty()
                    when (idx) {
                        0 -> e.fieldA = text
                        1 -> e.fieldB = text
                        else -> e.fieldC = text
                    }
                    e.dirty = true
                    root.setBackgroundColor(DIRTY)
                    listener.onEdited(e)
                }
                // Save once focus has left every cell of this row (mirrors the web "blur saves").
                cell.setOnFocusChangeListener { _, hasFocus ->
                    if (hasFocus) return@setOnFocusChangeListener
                    itemView.post {
                        val e = entry
                        if (e != null && !itemView.hasFocus()) listener.onRowLeft(e)
                    }
                }
            }
            delete.setOnClickListener { entry?.let(listener::onDelete) }
        }

        fun bind(e: Entry, position: Int) {
            binding = true
            entry = e
            val id = e.id?.take(8) ?: "unsaved"
            meta.text = "${position + 1} · $id"
            setIfDifferent(cells[0], e.fieldA)
            setIfDifferent(cells[1], e.fieldB)
            setIfDifferent(cells[2], e.fieldC)
            root.setBackgroundColor(if (e.dirty) DIRTY else Color.TRANSPARENT)
            binding = false
        }

        private fun setIfDifferent(et: EditText, value: String) {
            if (et.text.toString() != value) et.setText(value)
        }

        fun focusFirst() {
            cells[0].requestFocus()
        }
    }

    private companion object {
        val DIRTY: Int = Color.parseColor("#F5F5F5")
    }
}
