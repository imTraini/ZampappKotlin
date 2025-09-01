package com.example.myapplication_3.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.myapplication_3.R
import com.example.myapplication_3.databinding.ItemAdoptionStatusBinding
import com.example.myapplication_3.models.AdoptionRequest
import com.example.myapplication_3.models.Dog
import com.google.firebase.firestore.FirebaseFirestore

class AdoptionRequestsAdapter(private val onItemClick: (AdoptionRequest) -> Unit) :
    ListAdapter<AdoptionRequest, AdoptionRequestsAdapter.RequestViewHolder>(DiffCallback) {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val binding = ItemAdoptionStatusBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        val request = getItem(position)
        holder.bind(request)
        holder.itemView.setOnClickListener {
            onItemClick(request)
        }
    }

    inner class RequestViewHolder(private val binding: ItemAdoptionStatusBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(request: AdoptionRequest) {
            request.caneId?.let { caneId ->
                db.collection("cani").document(caneId).get().addOnSuccessListener { document ->
                    val dog = document.toObject(Dog::class.java)
                    dog?.let {
                        binding.tvDogName.text = it.nome
                        Glide.with(itemView.context)
                            .load(it.urlImmagine)
                            .placeholder(R.drawable.placeholder_dog)
                            .into(binding.ivDogPhoto)
                    }
                }
            }

            request.richiedenteId?.let { userId ->
                db.collection("utenti").document(userId).get().addOnSuccessListener { document ->
                    val nome = document.getString("nome") ?: ""
                    val cognome = document.getString("cognome") ?: ""
                    binding.tvRequesterInfo.text = "Richiesta da: $nome $cognome"
                }
            }
            updateProgressBar(request.status)
        }

        private fun updateProgressBar(status: String) {
            val inactiveStep = R.drawable.progress_step_inactive
            val inactiveLine = R.drawable.progress_line_inactive
            binding.step1Circle.setImageResource(inactiveStep)
            binding.step1Line.setBackgroundResource(inactiveLine)
            binding.step2Circle.setImageResource(inactiveStep)
            binding.step2Line.setBackgroundResource(inactiveLine)
            binding.step3Circle.setImageResource(inactiveStep)
            binding.step3Line.setBackgroundResource(inactiveLine)
            binding.step4Circle.setImageResource(inactiveStep)

            val activeStep = R.drawable.progress_step_active
            val activeLine = R.drawable.progress_line_active

            when (status) {
                "In elaborazione" -> binding.step1Circle.setImageResource(activeStep)
                "Attesa moduli" -> {
                    binding.step1Circle.setImageResource(activeStep)
                    binding.step1Line.setBackgroundResource(activeLine)
                    binding.step2Circle.setImageResource(activeStep)
                }
                "Attesa controllo abitazione" -> {
                    binding.step1Circle.setImageResource(activeStep)
                    binding.step1Line.setBackgroundResource(activeLine)
                    binding.step2Circle.setImageResource(activeStep)
                    binding.step2Line.setBackgroundResource(activeLine)
                    binding.step3Circle.setImageResource(activeStep)
                }
                "Accettata" -> {
                    binding.step1Circle.setImageResource(activeStep)
                    binding.step1Line.setBackgroundResource(activeLine)
                    binding.step2Circle.setImageResource(activeStep)
                    binding.step2Line.setBackgroundResource(activeLine)
                    binding.step3Circle.setImageResource(activeStep)
                    binding.step3Line.setBackgroundResource(activeLine)
                    binding.step4Circle.setImageResource(activeStep)
                }
            }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<AdoptionRequest>() {
        override fun areItemsTheSame(oldItem: AdoptionRequest, newItem: AdoptionRequest): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: AdoptionRequest, newItem: AdoptionRequest): Boolean {
            return oldItem == newItem
        }
    }
}
