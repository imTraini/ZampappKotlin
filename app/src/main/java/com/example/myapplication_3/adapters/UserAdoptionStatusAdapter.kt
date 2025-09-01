package com.example.myapplication_3.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.myapplication_3.R
import com.example.myapplication_3.databinding.ItemUserAdoptionStatusBinding
import com.example.myapplication_3.models.AdoptionRequest
import com.example.myapplication_3.models.Dog
import com.google.firebase.firestore.FirebaseFirestore

class UserAdoptionStatusAdapter : ListAdapter<AdoptionRequest, UserAdoptionStatusAdapter.StatusViewHolder>(DiffCallback) {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StatusViewHolder {
        val binding = ItemUserAdoptionStatusBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StatusViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StatusViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class StatusViewHolder(private val binding: ItemUserAdoptionStatusBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(request: AdoptionRequest) {
            request.caneId?.let { caneId ->
                db.collection("cani").document(caneId).get().addOnSuccessListener { doc ->
                    val dog = doc.toObject(Dog::class.java)
                    dog?.let {
                        binding.tvDogName.text = it.nome
                        Glide.with(itemView.context).load(it.urlImmagine)
                            .placeholder(R.drawable.placeholder_dog).into(binding.ivDogPhoto)
                    }
                }
            }
            request.canileId?.let { canileId ->
                db.collection("canili").document(canileId).get().addOnSuccessListener { doc ->
                    binding.tvCanileName.text = "Richiesta a: ${doc.getString("nomeCanile") ?: "Canile"}"
                }
            }
            updateUIBasedOnStatus(request.status)
        }

        private fun updateUIBasedOnStatus(status: String) {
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
            val rejectedStep = R.drawable.progress_step_rejected
            val rejectedLine = R.drawable.progress_line_rejected

            when (status) {
                "In elaborazione" -> {
                    binding.step1Circle.setImageResource(activeStep)
                    binding.tvStatusDescription.text = "Richiesta inviata, in attesa della risposta del canile."
                }
                "Attesa moduli" -> {
                    binding.step1Circle.setImageResource(activeStep)
                    binding.step1Line.setBackgroundResource(activeLine)
                    binding.step2Circle.setImageResource(activeStep)
                    binding.tvStatusDescription.text = "Attesa compilazione moduli idoneità (inviati via mail)."
                }
                "Attesa controllo abitazione" -> {
                    binding.step1Circle.setImageResource(activeStep)
                    binding.step1Line.setBackgroundResource(activeLine)
                    binding.step2Circle.setImageResource(activeStep)
                    binding.step2Line.setBackgroundResource(activeLine)
                    binding.step3Circle.setImageResource(activeStep)
                    binding.tvStatusDescription.text = "Attesa controllo abitazione."
                }
                "Accettata" -> {
                    binding.step1Circle.setImageResource(activeStep)
                    binding.step1Line.setBackgroundResource(activeLine)
                    binding.step2Circle.setImageResource(activeStep)
                    binding.step2Line.setBackgroundResource(activeLine)
                    binding.step3Circle.setImageResource(activeStep)
                    binding.step3Line.setBackgroundResource(activeLine)
                    binding.step4Circle.setImageResource(activeStep)
                    binding.tvStatusDescription.text = "Complimenti, cane adottato!"
                }
                "Rifiutata" -> {
                    binding.step1Circle.setImageResource(rejectedStep)
                    binding.step1Line.setBackgroundResource(rejectedLine)
                    binding.step2Circle.setImageResource(rejectedStep)
                    binding.step2Line.setBackgroundResource(rejectedLine)
                    binding.step3Circle.setImageResource(rejectedStep)
                    binding.step3Line.setBackgroundResource(rejectedLine)
                    binding.step4Circle.setImageResource(rejectedStep)
                    binding.tvStatusDescription.text = "La tua richiesta di adozione è stata rifiutata dal canile."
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
