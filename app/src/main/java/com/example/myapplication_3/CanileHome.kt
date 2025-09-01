package com.example.myapplication_3.ui.canile

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication_3.adapters.ActiveAlertsAdapter
import com.example.myapplication_3.adapters.NewsAdapter
import com.example.myapplication_3.databinding.FragmentCanileHomeBinding
import com.example.myapplication_3.models.Dog
import com.example.myapplication_3.models.News
import com.example.myapplication_3.ui.news.AddNewsActivity
import com.example.myapplication_3.ui.news.NewsDetailActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.example.myapplication_3.R

class CanileHome : Fragment() {

    private var _binding: FragmentCanileHomeBinding? = null
    private val binding get() = _binding!!

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var latestAlertAdapter: ActiveAlertsAdapter
    private lateinit var newsAdapter: NewsAdapter

    private var newsListener: ListenerRegistration? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCanileHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupLatestAlertRecyclerView()
        setupNewsRecyclerView()

        loadLatestAlert()
        loadNews(filterMyNews = false)

        setupNewsFilterButtons()

        binding.fabAddNews.setOnClickListener {
            startActivity(Intent(requireContext(), AddNewsActivity::class.java))
        }
    }

    private fun setupNewsFilterButtons() {
        binding.buttonAllNews.setOnClickListener {
            loadNews(filterMyNews = false)
        }

        binding.buttonMyNews.setOnClickListener {
            loadNews(filterMyNews = true)
        }
    }

    private fun setupLatestAlertRecyclerView() {
        latestAlertAdapter = ActiveAlertsAdapter(isCanile = true)
        binding.rvLatestAlert.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = latestAlertAdapter
        }
    }

    private fun setupNewsRecyclerView() {
        val currentUserId = auth.currentUser?.uid ?: ""

        newsAdapter = NewsAdapter(
            currentUserId = currentUserId,
            onItemClick = { news ->
                val intent = Intent(requireContext(), NewsDetailActivity::class.java).apply {
                    putExtra("NEWS_TITLE", news.titolo)
                    putExtra("NEWS_DESCRIPTION", news.descrizione)
                    putExtra("NEWS_IMAGE_URL", news.urlImmagine)
                }
                startActivity(intent)
            },
            onDeleteClick = { news ->
                showDeleteConfirmationDialog(news)
            }
        )

        binding.rvNews.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = newsAdapter
        }
    }

    private fun showDeleteConfirmationDialog(news: News) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Conferma eliminazione")
            .setMessage("Sei sicuro di voler eliminare questa news? L'azione è irreversibile.")
            .setNegativeButton("Annulla", null)
            .setPositiveButton("Elimina") { _, _ ->
                deleteNewsFromFirestore(news)
            }
            .show()
    }

    private fun deleteNewsFromFirestore(news: News) {
        if (news.id.isEmpty()) {
            Toast.makeText(context, "Errore: ID della news non valido.", Toast.LENGTH_SHORT).show()
            return
        }
        db.collection("news").document(news.id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(context, "News eliminata con successo.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore durante l'eliminazione: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadLatestAlert() {
        db.collection("cani")
            .whereEqualTo("status", "smarrito")
            .orderBy("dataSmarrimento", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.e("CanileHome", "Errore caricamento ultima segnalazione", e)
                    return@addSnapshotListener
                }

                val latestAlertList = snapshots?.toObjects(Dog::class.java) ?: emptyList()
                val hasAlerts = latestAlertList.isNotEmpty()
                binding.tvLatestAlertTitle.isVisible = hasAlerts
                binding.rvLatestAlert.isVisible = hasAlerts
                binding.tvNoAlerts.isVisible = !hasAlerts
                latestAlertAdapter.submitList(latestAlertList)
            }
    }

    private fun loadNews(filterMyNews: Boolean) {
        newsListener?.remove()

        val currentUserId = auth.currentUser?.uid
        Log.d("CanileHome", "ID Utente Corrente: $currentUserId")

        var query: Query = db.collection("news")

        if (filterMyNews) {
            if (currentUserId == null) {
                Toast.makeText(context, "Devi effettuare l'accesso per vedere le tue news", Toast.LENGTH_SHORT).show()
                newsAdapter.submitList(emptyList())
                return
            }
            query = query.whereEqualTo("autoreId", currentUserId)
        }

        newsListener = query.orderBy("dataCreazione", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.e("CanileHome", "Errore caricamento news", e)
                    return@addSnapshotListener
                }
                val newsList = snapshots?.toObjects(News::class.java) ?: emptyList()
                newsAdapter.submitList(newsList)
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        newsListener?.remove()
        _binding = null
    }
}