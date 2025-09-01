package com.example.myapplication_3.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.myapplication_3.databinding.ItemDogSelectionBinding
import com.example.myapplication_3.models.Dog

class SosSelectionAdapter(private val onDogSelected: (Dog) -> Unit) :
    ListAdapter<Dog, SosSelectionAdapter.DogViewHolder>(DogDiffCallback()) {

    private var selectedPosition = RecyclerView.NO_POSITION

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DogViewHolder {
        val binding = ItemDogSelectionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DogViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DogViewHolder, position: Int) {
        val dog = getItem(position)
        holder.bind(dog, position == selectedPosition)
        holder.itemView.setOnClickListener {
            if (selectedPosition != holder.adapterPosition) {
                notifyItemChanged(selectedPosition)
                selectedPosition = holder.adapterPosition
                notifyItemChanged(selectedPosition)
                onDogSelected(dog)
            }
        }
    }

    fun clearSelection() {
        val previousSelectedPosition = selectedPosition
        selectedPosition = RecyclerView.NO_POSITION
        if (previousSelectedPosition != -1) {
            notifyItemChanged(previousSelectedPosition)
        }
    }

    class DogViewHolder(private val binding: ItemDogSelectionBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(dog: Dog, isSelected: Boolean) {
            binding.tvDogName.text = dog.nome
            Glide.with(binding.root.context)
                .load(dog.urlImmagine)
                .into(binding.ivDogImage)
            if (isSelected) {
                binding.dogCard.setBackgroundColor(Color.parseColor("#73AAEA"))
            } else {
                binding.dogCard.setBackgroundColor(Color.TRANSPARENT)
            }
        }
    }

    class DogDiffCallback : DiffUtil.ItemCallback<Dog>() {
        override fun areItemsTheSame(oldItem: Dog, newItem: Dog): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Dog, newItem: Dog): Boolean = oldItem == newItem
    }
}