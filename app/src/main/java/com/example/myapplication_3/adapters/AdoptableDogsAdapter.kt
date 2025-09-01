package com.example.myapplication_3.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.myapplication_3.R
import com.example.myapplication_3.databinding.ItemDogAdoptionBinding
import com.example.myapplication_3.models.AdoptionRequest
import com.example.myapplication_3.models.Dog
import java.util.Calendar
import java.util.concurrent.TimeUnit

class AdoptableDogsAdapter(private val onDogClick: (Dog) -> Unit) : RecyclerView.Adapter<AdoptableDogsAdapter.DogViewHolder>() {

    private var dogs: List<Dog> = emptyList()
    private var userRequests: List<AdoptionRequest> = emptyList()

    fun setDogs(dogs: List<Dog>) {
        this.dogs = dogs
        notifyDataSetChanged()
    }

    fun setAdoptionRequests(requests: List<AdoptionRequest>) {
        this.userRequests = requests
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DogViewHolder {
        val binding = ItemDogAdoptionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DogViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DogViewHolder, position: Int) {
        val dog = dogs[position]
        holder.bind(dog, userRequests)
        holder.itemView.setOnClickListener {
            onDogClick(dog)
        }
    }

    override fun getItemCount(): Int = dogs.size

    class DogViewHolder(private val binding: ItemDogAdoptionBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(dog: Dog, userRequests: List<AdoptionRequest>) {
            binding.tvDogName.text = dog.nome
            val isRequested = userRequests.any { it.caneId == dog.id }
            if (isRequested) {
                // Se c'è una richiesta per questo cane, colora lo sfondo
                val celesteColor = ContextCompat.getColor(binding.root.context, R.color.grigetto)
                binding.root.setCardBackgroundColor(celesteColor)
            } else {
                // Altrimenti, usa il colore di default
                val whiteColor = ContextCompat.getColor(binding.root.context, R.color.white)
                binding.root.setCardBackgroundColor(whiteColor)
            }

            dog.dataNascita?.let { birthTimestamp ->
                val birthDate = birthTimestamp.toDate()
                val today = Calendar.getInstance().time
                val diffInMillis = today.time - birthDate.time

                val days = TimeUnit.MILLISECONDS.toDays(diffInMillis)
                val years = days / 365
                val months = (days % 365) / 30

                val ageText = when {
                    years > 1 -> "$years anni"
                    years == 1L -> "1 anno"
                    months > 1 -> "$months mesi"
                    months == 1L -> "1 mese"
                    else -> "Meno di un mese"
                }
                binding.tvDogDetails.text = ageText
            } ?: run {
                binding.tvDogDetails.text = "Età sconosciuta"
            }

            Glide.with(binding.ivDogPhoto.context)
                .load(dog.urlImmagine)
                .placeholder(R.drawable.placeholder_dog)
                .into(binding.ivDogPhoto)

            if (dog.sesso.equals("maschio", true)) {
                binding.ivDogGender.setImageResource(R.drawable.ic_male)
                binding.ivDogGender.visibility = View.VISIBLE
            } else if (dog.sesso.equals("femmina", true)) {
                binding.ivDogGender.setImageResource(R.drawable.ic_female)
                binding.ivDogGender.visibility = View.VISIBLE
            } else {
                binding.ivDogGender.visibility = View.GONE
            }
        }
    }
}