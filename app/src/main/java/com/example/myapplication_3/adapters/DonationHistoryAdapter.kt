package com.example.myapplication_3.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication_3.databinding.ItemDonationHistoryBinding
import com.example.myapplication_3.models.Donation

class DonationHistoryAdapter : ListAdapter<Donation, DonationHistoryAdapter.DonationViewHolder>(DonationDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonationViewHolder {
        val binding = ItemDonationHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DonationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DonationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class DonationViewHolder(private val binding: ItemDonationHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(donation: Donation) {
            binding.tvDonationText.text = "${donation.donatoreNome} ha donato"
            binding.tvDonationAmount.text = "${donation.importo} tokens"
        }
    }

    class DonationDiffCallback : DiffUtil.ItemCallback<Donation>() {
        override fun areItemsTheSame(oldItem: Donation, newItem: Donation): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Donation, newItem: Donation): Boolean = oldItem == newItem
    }
}