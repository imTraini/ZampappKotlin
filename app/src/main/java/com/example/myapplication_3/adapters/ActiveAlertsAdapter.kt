package com.example.myapplication_3.adapters

import android.content.Context
import android.location.Geocoder
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.myapplication_3.R
import com.example.myapplication_3.databinding.ItemActiveAlertBinding
import com.example.myapplication_3.models.Dog
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

class ActiveAlertsAdapter(
    private val onResolve: ((dog: Dog, found: Boolean) -> Unit)? = null,
    private val isCanile: Boolean = false
) : ListAdapter<Dog, ActiveAlertsAdapter.AlertViewHolder>(DogDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val binding = ItemActiveAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AlertViewHolder(binding, onResolve, isCanile)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class AlertViewHolder(
        private val binding: ItemActiveAlertBinding,
        private val onResolve: ((dog: Dog, found: Boolean) -> Unit)?,
        private val isCanile: Boolean
    ) : RecyclerView.ViewHolder(binding.root) {


        private var geocodingJob: Job? = null

        fun bind(dog: Dog) {

            geocodingJob?.cancel()

            binding.tvSosName.text = dog.nome

            dog.dataSmarrimento?.let {
                val sdf = SimpleDateFormat("dd/MM/yyyy 'alle' HH:mm", Locale.ITALY)
                binding.tvLostSince.text = "Smarrito il ${sdf.format(it.toDate())}"
            }

            Glide.with(itemView.context)
                .load(dog.urlImmagine)
                .placeholder(R.drawable.placeholder_dog) // Aggiungi un placeholder
                .circleCrop()
                .into(binding.ivSosImage)

            if (isCanile) {
                binding.tvTelefono.visibility = View.VISIBLE
                binding.tvPosizione.visibility = View.VISIBLE
                binding.btnDogFound.visibility = View.GONE
                binding.btnCancelAlert.visibility = View.GONE

                binding.tvTelefono.text = "Numero: ${dog.telefonoProprietario ?: "Non disponibile"}"


                binding.tvPosizione.text = "Zona: Caricamento..."
                dog.posizioneSmarrimento?.let { geoPoint ->
                    geocodingJob = CoroutineScope(Dispatchers.Main).launch {
                        val address = getAddressInBackground(itemView.context, geoPoint)
                        binding.tvPosizione.text = "Zona: $address"
                    }
                } ?: run {
                    binding.tvPosizione.text = "Zona: Non disponibile"
                }

            } else {
                binding.tvTelefono.visibility = View.GONE
                binding.tvPosizione.visibility = View.GONE
                binding.btnDogFound.visibility = View.VISIBLE
                binding.btnCancelAlert.visibility = View.VISIBLE

                binding.btnDogFound.setOnClickListener { onResolve?.invoke(dog, true) }
                binding.btnCancelAlert.setOnClickListener { onResolve?.invoke(dog, false) }
            }
        }

        private suspend fun getAddressInBackground(context: Context, geoPoint: GeoPoint): String = withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocation(geoPoint.latitude, geoPoint.longitude, 1)
                if (addresses != null && addresses.isNotEmpty()) {
                    val address = addresses[0]
                    "${address.locality ?: ""}, ${address.adminArea ?: ""}".trim(',', ' ')
                } else {
                    "Indirizzo non disponibile"
                }
            } catch (e: Exception) {
                "Posizione non trovata"
            }
        }
    }

    class DogDiffCallback : DiffUtil.ItemCallback<Dog>() {
        override fun areItemsTheSame(oldItem: Dog, newItem: Dog): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Dog, newItem: Dog): Boolean {
            return oldItem == newItem
        }
    }
}