package com.stan.sumai.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.stan.sumai.data.NoteEntity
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
            binding.tvContentPreview.text = note.content
            binding.tvDate.text           = dateFormat.format(Date(note.createdAt))

            // Reseteo explícito del badge en cada bind para evitar fugas al reciclar.
            // Por ahora siempre oculto; se activará cuando NoteEntity guarde el resumen.
            binding.badgeSummary.visibility = View.GONE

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
