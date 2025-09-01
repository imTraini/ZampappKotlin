package com.example.myapplication_3

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication_3.adapters.ActiveAlertsAdapter
import com.example.myapplication_3.databinding.FragmentCanileSosBinding
import com.example.myapplication_3.models.Dog
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class CanileSosFragment : Fragment() {

    private var _binding: FragmentCanileSosBinding? = null
    private val binding get() = _binding!!

    private val db = FirebaseFirestore.getInstance()
    private lateinit var alertsAdapter: ActiveAlertsAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCanileSosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        loadAllActiveAlerts()
    }

    private fun setupRecyclerView() {
        alertsAdapter = ActiveAlertsAdapter(
            isCanile = true
        )

        binding.rvAllActiveAlerts.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = alertsAdapter
        }
    }

    private fun loadAllActiveAlerts() {
        db.collection("cani")
            .whereEqualTo("status", "smarrito")
            .orderBy("dataSmarrimento", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.e("CanileSosFragment", "Errore nel caricare gli allarmi", e)
                    return@addSnapshotListener
                }

                val allAlerts = snapshots?.toObjects(Dog::class.java) ?: emptyList()
                alertsAdapter.submitList(allAlerts)
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
