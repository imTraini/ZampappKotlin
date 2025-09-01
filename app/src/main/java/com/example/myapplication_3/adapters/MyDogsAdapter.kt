package com.example.myapplication_3.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.myapplication_3.R
import com.example.myapplication_3.models.Dog

class MyDogsAdapter(
    private val onAddDogClick: () -> Unit,
    private val onDogClick: (Dog) -> Unit,
    private val onEditDogClick: (Dog) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val VIEW_TYPE_DOG = 0
        const val VIEW_TYPE_ADD_BUTTON = 1
    }

    private val dogs = mutableListOf<Dog>()
    private var isCanileAccount: Boolean = false

    fun setDogs(newDogs: List<Dog>) {
        dogs.clear()
        dogs.addAll(newDogs.sortedBy { it.dataAggiunta?.toDate() })
        notifyDataSetChanged()
    }

    fun setAccountType(accountType: String) {
        this.isCanileAccount = (accountType == "canile")
    }

    override fun getItemViewType(position: Int): Int {
        return if (isCanileAccount) {
            if (position == 0) VIEW_TYPE_ADD_BUTTON else VIEW_TYPE_DOG
        } else {
            if (position < dogs.size) VIEW_TYPE_DOG else VIEW_TYPE_ADD_BUTTON
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view: View
        val viewHolder: RecyclerView.ViewHolder

        if (viewType == VIEW_TYPE_DOG) {
            view = LayoutInflater.from(parent.context).inflate(R.layout.item_dog_profile, parent, false)
            viewHolder = DogViewHolder(view)
        } else {
            view = LayoutInflater.from(parent.context).inflate(R.layout.item_add_dog, parent, false)
            viewHolder = AddDogViewHolder(view)
        }
        if (!isCanileAccount) {
            val widthInDp = 150
            val widthInPixels = (widthInDp * parent.context.resources.displayMetrics.density).toInt()
            val layoutParams = view.layoutParams
            layoutParams.width = widthInPixels
            view.layoutParams = layoutParams
        }

        return viewHolder
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder.itemViewType == VIEW_TYPE_DOG) {
            val dog = if (isCanileAccount) dogs[position - 1] else dogs[position]
            (holder as DogViewHolder).bind(dog)
            holder.itemView.setOnClickListener { onDogClick(dog) }
            holder.editButton.setOnClickListener { onEditDogClick(dog) }
        } else {
            (holder as AddDogViewHolder).bind(onAddDogClick)
        }
    }

    override fun getItemCount(): Int {
        return dogs.size + 1
    }

    inner class DogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dogImage: ImageView = itemView.findViewById(R.id.iv_dog_image)
        private val dogName: TextView = itemView.findViewById(R.id.tv_dog_name)
        val editButton: ImageView = itemView.findViewById(R.id.iv_edit_dog)

        fun bind(dog: Dog) {
            dogName.text = dog.nome
            if (dog.urlImmagine.isNotEmpty()) {
                Glide.with(itemView.context)
                    .load(dog.urlImmagine)
                    .placeholder(R.drawable.placeholder_dog)
                    .error(R.drawable.placeholder_dog)
                    .into(dogImage)
            } else {
                dogImage.setImageResource(R.drawable.placeholder_dog)
            }
        }
    }

    inner class AddDogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(onAddDogClick: () -> Unit) {
            itemView.setOnClickListener { onAddDogClick() }
        }
    }
}