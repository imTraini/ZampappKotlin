package com.example.myapplication_3.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.myapplication_3.databinding.ItemNewsBinding
import com.example.myapplication_3.models.News

class NewsAdapter(
    private val currentUserId: String? = null,
    private val onItemClick: (News) -> Unit,
    private val onDeleteClick: ((News) -> Unit)? = null
) : ListAdapter<News, NewsAdapter.NewsViewHolder>(NewsDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NewsViewHolder {
        val binding = ItemNewsBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NewsViewHolder(binding, currentUserId, onItemClick, onDeleteClick)
    }

    override fun onBindViewHolder(holder: NewsViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class NewsViewHolder(
        private val binding: ItemNewsBinding,
        private val currentUserId: String?,
        private val onItemClick: (News) -> Unit,
        private val onDeleteClick: ((News) -> Unit)?
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(news: News) {
            binding.tvNewsItemTitle.text = news.titolo
            binding.tvNewsItemDescription.text = news.descrizione

            Glide.with(binding.root.context).load(news.urlImmagine).into(binding.ivNewsItemImage)
            val isOwner = currentUserId != null && news.autoreId == currentUserId
            binding.btnDeleteNews.isVisible = isOwner

            if (isOwner) {
                binding.btnDeleteNews.setOnClickListener {
                    onDeleteClick?.invoke(news)
                }
            }

            itemView.setOnClickListener {
                onItemClick(news)
            }
        }
    }

    class NewsDiffCallback : DiffUtil.ItemCallback<News>() {
        override fun areItemsTheSame(oldItem: News, newItem: News): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: News, newItem: News): Boolean = oldItem == newItem
    }
}