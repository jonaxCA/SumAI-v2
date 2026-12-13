package com.stan.sumai.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.stan.sumai.R
import com.stan.sumai.data.NoteEntity
import com.stan.sumai.data.OcrStatus
import com.stan.sumai.databinding.ItemNoteBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter con ListAdapter + DiffUtil.
 * Ahora también gestiona el badge "Resumen" del nuevo layout item_note.xml.
 */
class NoteAdapter(
    private val onClick: (NoteEntity) -> Unit
) : ListAdapter<NoteEntity, NoteAdapter.NoteViewHolder>(DiffCallback) {

    companion object DiffCallback : DiffUtil.ItemCallback<NoteEntity>() {
        override fun areItemsTheSame(oldItem: NoteEntity, newItem: NoteEntity): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: NoteEntity, newItem: NoteEntity): Boolean =
            oldItem == newItem
    }

    inner class NoteViewHolder(
        private val binding: ItemNoteBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("es", "MX"))

        fun bind(note: NoteEntity) {
            binding.tvTitle.text          = note.title
            val context = binding.root.context
            binding.tvContentPreview.text = when {
                note.isProcessingOcr                  -> context.getString(R.string.ocr_processing)
                note.ocrStatus == OcrStatus.ERROR     -> context.getString(R.string.ocr_error_preview)
                else                                  -> note.content
            }
            binding.tvDate.text           = dateFormat.format(Date(note.createdAt))

            // Se asigna en cada bind (visible u oculto) para evitar fugas al reciclar.
            binding.badgeSummary.visibility =
                if (note.summary.isNullOrBlank()) View.GONE else View.VISIBLE

            binding.root.setOnClickListener { onClick(note) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val binding = ItemNoteBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return NoteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
