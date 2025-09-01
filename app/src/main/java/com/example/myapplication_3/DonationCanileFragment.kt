package com.example.myapplication_3

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication_3.adapters.DonationHistoryAdapter
import com.example.myapplication_3.databinding.FragmentDonationCanileBinding
import com.example.myapplication_3.models.Donation
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class DonationCanileFragment : Fragment() {

    private var _binding: FragmentDonationCanileBinding? = null
    private val binding get() = _binding!!

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var donationAdapter: DonationHistoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDonationCanileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        listenForDonations()
        listenForTokenBalance()
    }

    private fun setupRecyclerView() {
        donationAdapter = DonationHistoryAdapter()
        binding.rvDonationsHistory.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = donationAdapter
        }
    }

    private fun listenForTokenBalance() {
        val canileId = auth.currentUser?.uid ?: return
        db.collection("canili").document(canileId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("DonationCanile", "Listen failed.", error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val tokens = snapshot.getLong("tokens") ?: 0
                    binding.tvCanileTokens.text = "Saldo: $tokens Tokens"
                }
            }
    }

    private fun listenForDonations() {
        val canileId = auth.currentUser?.uid ?: return
        db.collection("donazioni")
            .whereEqualTo("riceventeId", canileId)
            .orderBy("dataDonazione", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("DonationCanile", "Listen error", e)
                    return@addSnapshotListener
                }
                val donations = snapshots?.toObjects(Donation::class.java) ?: emptyList()
                donationAdapter.submitList(donations)
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}