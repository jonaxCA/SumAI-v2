package com.stan.sumai.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.stan.sumai.R
import com.stan.sumai.data.NotePageEntity
import com.stan.sumai.data.OcrEngine
import com.stan.sumai.databinding.ItemScanPageBinding

/** Miniaturas de las páginas escaneadas, con el motor que leyó cada una. */
class ScanPageAdapter(
    private val onClick: (NotePageEntity) -> Unit
) : ListAdapter<NotePageEntity, ScanPageAdapter.PageViewHolder>(Diff) {

    private object Diff : DiffUtil.ItemCallback<NotePageEntity>() {
        override fun areItemsTheSame(a: NotePageEntity, b: NotePageEntity) = a.id == b.id
        override fun areContentsTheSame(a: NotePageEntity, b: NotePageEntity) = a == b
    }

    inner class PageViewHolder(private val binding: ItemScanPageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(page: NotePageEntity) {
            val context = binding.root.context
            val number = page.pageIndex + 1
            val engine = when (page.engine) {
                OcrEngine.GEMINI -> context.getString(R.string.ocr_engine_gemini)
                OcrEngine.ML_KIT -> context.getString(R.string.ocr_engine_mlkit)
                else             -> context.getString(R.string.ocr_engine_pending)
            }
            binding.tvPageLabel.text = context.getString(R.string.ocr_page_label, number, engine)
            binding.ivPage.contentDescription = context.getString(R.string.ocr_page_description, number)
            // Miniatura reducida (~1/8): decodificar la foto completa sería
            // lento y gastaría memoria por cada página.
            binding.ivPage.setImageBitmap(decodeSampled(page.imagePath, THUMB_PX))
            binding.root.setOnClickListener { onClick(page) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = PageViewHolder(
        ItemScanPageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private const val THUMB_PX = 256

        /** Decodifica la imagen reducida para que su lado mayor quede cerca de [targetPx]. */
        fun decodeSampled(path: String, targetPx: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= targetPx) sample *= 2
            return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
}
