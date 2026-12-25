package com.example.motionpro

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

class QuoteListAdapter(
    private val categoryLabels: Map<String, String>,
    private val isFavoriteProvider: (String) -> Boolean,
    private val favoriteColorProvider: (Boolean) -> Int,
    private val onItemClick: (Quote) -> Unit,
    private val onFavoriteClick: (Quote) -> Unit
) : RecyclerView.Adapter<QuoteListAdapter.QuoteViewHolder>() {

    private var items: List<Quote> = emptyList()

    fun submitList(newItems: List<Quote>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QuoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_quote_library, parent, false)
        return QuoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: QuoteViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class QuoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvText: TextView = itemView.findViewById(R.id.tvItemQuoteText)
        private val tvCategory: TextView = itemView.findViewById(R.id.tvItemCategory)
        private val tvAuthor: TextView = itemView.findViewById(R.id.tvItemAuthor)
        private val btnFav: MaterialButton = itemView.findViewById(R.id.btnItemFavorite)

        fun bind(quote: Quote) {
            tvText.text = quote.text
            tvCategory.text = categoryLabels[quote.category] ?: quote.category
            if (quote.author.isNotEmpty()) {
                tvAuthor.text = "— ${quote.author}"
                tvAuthor.visibility = View.VISIBLE
            } else {
                tvAuthor.text = ""
                tvAuthor.visibility = View.GONE
            }

            val isFav = isFavoriteProvider(quote.id)
            btnFav.setIconResource(
                if (isFav) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
            )
            btnFav.iconTint = ColorStateList.valueOf(favoriteColorProvider(isFav))

            itemView.setOnClickListener { onItemClick(quote) }
            btnFav.setOnClickListener { onFavoriteClick(quote) }
        }
    }
}
