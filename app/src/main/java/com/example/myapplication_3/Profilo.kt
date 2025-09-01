package com.example.myapplication_3

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.myapplication_3.adapters.MyDogsAdapter
import com.example.myapplication_3.adapters.UserAdoptionStatusAdapter
import com.example.myapplication_3.databinding.FragmentProfiloBinding
import com.example.myapplication_3.models.AdoptionRequest
import com.example.myapplication_3.models.Dog
import com.example.myapplication_3.ui.dogs.AddDogActivity
import com.example.myapplication_3.ui.dogs.EditDogActivity
import com.example.myapplication_3.ui.profile.EditProfileActivity
import com.example.myapplication_3.utils.GridSpacingItemDecoration
import com.example.myapplication_3.utils.HorizontalSpacingItemDecoration
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.Calendar

class Profilo : Fragment() {

    private var _binding: FragmentProfiloBinding? = null
    private val binding get() = _binding!!

    private val firebaseAuth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private lateinit var myDogsAdapter: MyDogsAdapter
    private lateinit var userAdoptionStatusAdapter: UserAdoptionStatusAdapter
    private var accountType: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfiloBinding.inflate(inflater, container, false)

        setupRecyclerViews()
        loadMyDogs()

        binding.btnLogout.setOnClickListener {
            firebaseAuth.signOut()
            Toast.makeText(requireContext(), "Logout effettuato", Toast.LENGTH_SHORT).show()
            startActivity(Intent(activity, SignInActivity::class.java))
            activity?.finish()
        }

        binding.btnEditProfile.setOnClickListener {
            val intent = Intent(requireContext(), EditProfileActivity::class.java)
            intent.putExtra(EditProfileActivity.EXTRA_ACCOUNT_TYPE, accountType)
            startActivity(intent)
        }

        return binding.root
    }

    override fun onResume() {
        super.onResume()
        mostraDatiProfilo()
    }

    private fun mostraDatiProfilo() {
        val currentUser = firebaseAuth.currentUser
        if (currentUser == null) {
            handleNoProfileFound(null, null)
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.ivProfilePic.visibility = View.GONE
        binding.tvUserName.visibility = View.GONE
        binding.tvUserEmail.visibility = View.GONE
        binding.btnEditProfile.visibility = View.GONE
        binding.btnLogout.visibility = View.GONE
        binding.tvYourDogsTitle.visibility = View.GONE
        binding.rvMyDogs.visibility = View.GONE
        binding.tvCanileDogsTitle.visibility = View.GONE
        binding.tvAdoptionStatusTitle.visibility = View.GONE
        binding.rvAdoptionStatus.visibility = View.GONE

        val uid = currentUser.uid
        db.collection("utenti").document(uid).get()
            .addOnSuccessListener { utenteDoc ->
                if (utenteDoc.exists()) {
                    accountType = "utente"
                    handleUserProfile(utenteDoc, currentUser)
                    loadUserRequests(uid)
                } else {
                    db.collection("canili").document(uid).get()
                        .addOnSuccessListener { canileDoc ->
                            if (canileDoc.exists()) {
                                accountType = "canile"
                                handleCanileProfile(canileDoc, currentUser)
                            } else {
                                handleNoProfileFound(currentUser, uid)
                            }
                        }.addOnFailureListener { e ->
                            Log.e("Profilo", "Errore nel caricamento dati canile: ${e.message}", e)
                            mostraErroreCaricamento()
                        }
                }
            }.addOnFailureListener { e ->
                Log.e("Profilo", "Errore nel caricamento dati utente: ${e.message}", e)
                mostraErroreCaricamento()
            }
    }

    private fun handleUserProfile(utenteDoc: DocumentSnapshot, currentUser: FirebaseUser) {
        val nome = utenteDoc.getString("nome") ?: "Nome"
        val cognome = utenteDoc.getString("cognome") ?: ""
        val email = utenteDoc.getString("email") ?: currentUser.email ?: ""
        val profilePicUrl = utenteDoc.getString("profilePicUrl")

        binding.tvUserName.text = "$nome $cognome".trim()
        binding.tvUserEmail.text = email

        binding.tvYourDogsTitle.visibility = View.VISIBLE
        binding.rvMyDogs.visibility = View.VISIBLE
        binding.tvCanileDogsTitle.visibility = View.GONE

        setupAccountSpecificUI("utente")

        caricaImmagineProfilo(profilePicUrl)
        nascondiProgressBarERipristinaUI()
    }

    private fun handleCanileProfile(canileDoc: DocumentSnapshot, currentUser: FirebaseUser) {
        if (_binding == null) return

        val nome = canileDoc.getString("nomeCanile") ?: "Nome Canile"
        val email = canileDoc.getString("email") ?: currentUser.email ?: ""
        val profilePicUrl = canileDoc.getString("profilePicUrl")

        binding.tvUserName.text = nome
        binding.tvUserEmail.text = email

        binding.tvCanileDogsTitle.visibility = View.VISIBLE
        binding.rvMyDogs.visibility = View.VISIBLE
        binding.tvYourDogsTitle.visibility = View.GONE
        binding.tvAdoptionStatusTitle.visibility = View.GONE
        binding.rvAdoptionStatus.visibility = View.GONE

        setupAccountSpecificUI("canile")

        caricaImmagineProfilo(profilePicUrl)
        nascondiProgressBarERipristinaUI()
    }

    private fun setupAccountSpecificUI(type: String?) {
        if (_binding == null) return

        while (binding.rvMyDogs.itemDecorationCount > 0) {
            binding.rvMyDogs.removeItemDecorationAt(0)
        }

        myDogsAdapter.setAccountType(type ?: "utente")

        if (type == "canile") {
            val larghezzaColonnaDp = 160
            val larghezzaSchermoPx = resources.displayMetrics.widthPixels
            val larghezzaColonnaPx = (larghezzaColonnaDp * resources.displayMetrics.density).toInt()
            val spanCount = (larghezzaSchermoPx / larghezzaColonnaPx).coerceAtLeast(1)

            binding.rvMyDogs.layoutManager = GridLayoutManager(requireContext(), spanCount)

            val spacingInPixels = (12 * resources.displayMetrics.density).toInt()
            binding.rvMyDogs.addItemDecoration(GridSpacingItemDecoration(spanCount, spacingInPixels, true))

        } else {
            binding.rvMyDogs.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

            val spacingInPixels = (12 * resources.displayMetrics.density).toInt()
            binding.rvMyDogs.addItemDecoration(HorizontalSpacingItemDecoration(spacingInPixels))
        }
    }

    private fun handleNoProfileFound(currentUser: FirebaseUser?, uid: String?) {
        if (_binding == null) return

        binding.tvUserName.text = "Utente non registrato"
        binding.tvUserEmail.text = currentUser?.email ?: ""
        binding.ivProfilePic.setImageResource(R.drawable.ic_default_profile)
        Log.w("Profilo", "Documento non trovato per UID: $uid")

        binding.tvYourDogsTitle.visibility = View.GONE
        binding.rvMyDogs.visibility = View.GONE
        binding.tvCanileDogsTitle.visibility = View.GONE
        binding.tvAdoptionStatusTitle.visibility = View.GONE
        binding.rvAdoptionStatus.visibility = View.GONE

        nascondiProgressBarERipristinaUI()
    }

    private fun nascondiProgressBarERipristinaUI() {
        if (_binding == null) return

        binding.progressBar.visibility = View.GONE
        binding.ivProfilePic.visibility = View.VISIBLE
        binding.tvUserName.visibility = View.VISIBLE
        binding.tvUserEmail.visibility = View.VISIBLE
        binding.btnEditProfile.visibility = View.VISIBLE
        binding.btnLogout.visibility = View.VISIBLE
    }

    private fun caricaImmagineProfilo(url: String?) {
        if (_binding == null) return

        if (!url.isNullOrEmpty()) {
            Glide.with(requireContext())
                .load(url)
                .into(binding.ivProfilePic)
        } else {
            binding.ivProfilePic.setImageResource(R.drawable.ic_default_profile)
        }
    }

    private fun mostraErroreCaricamento() {
        if (_binding == null) return

        binding.progressBar.visibility = View.GONE
        binding.ivProfilePic.visibility = View.VISIBLE
        binding.tvUserName.visibility = View.VISIBLE
        binding.tvUserEmail.visibility = View.VISIBLE
        binding.btnEditProfile.visibility = View.VISIBLE
        binding.btnLogout.visibility = View.VISIBLE

        binding.tvUserName.text = "Errore nel caricamento"
        binding.tvUserEmail.text = ""
        binding.ivProfilePic.setImageResource(R.drawable.ic_default_profile)
        Toast.makeText(requireContext(), "Errore nel caricamento dati utente.", Toast.LENGTH_SHORT).show()
    }

    private fun setupRecyclerViews() {
        myDogsAdapter = MyDogsAdapter(
            onAddDogClick = {
                val intent = Intent(requireContext(), AddDogActivity::class.java)
                intent.putExtra("accountType", accountType)
                startActivity(intent)
            },
            onDogClick = { dog ->
                Toast.makeText(requireContext(), "Hai cliccato su ${dog.nome}!", Toast.LENGTH_SHORT).show()
            },
            onEditDogClick = { dog ->
                Toast.makeText(requireContext(), "Modifica ${dog.nome}!", Toast.LENGTH_SHORT).show()
                val intent = Intent(requireContext(), EditDogActivity::class.java)
                intent.putExtra("dogId", dog.id)
                startActivity(intent)
            }
        )

        binding.rvMyDogs.apply {
            adapter = myDogsAdapter
        }

        userAdoptionStatusAdapter = UserAdoptionStatusAdapter()
        binding.rvAdoptionStatus.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            adapter = userAdoptionStatusAdapter
        }
    }

    private fun loadMyDogs() {
        val userId = firebaseAuth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(requireContext(), "Utente non loggato.", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("cani")
            .whereEqualTo("proprietarioId", userId)
            .orderBy("dataAggiunta", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.e("Profilo", "Errore nel caricare i cani di proprietà: ${e.message}", e)
                    return@addSnapshotListener
                }

                val dogsList = mutableListOf<Dog>()
                snapshots?.forEach { document ->
                    val dog = document.toObject(Dog::class.java)
                    dog.id = document.id
                    dogsList.add(dog)
                }
                myDogsAdapter.setDogs(dogsList)
            }
    }

    private fun loadUserRequests(userId: String) {
        db.collection("richiesteAdozione")
            .whereEqualTo("richiedenteId", userId)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.e("Profilo", "Errore nel caricare le richieste di adozione: ${e.message}", e)
                    return@addSnapshotListener
                }
                val allRequests = snapshots?.toObjects(AdoptionRequest::class.java) ?: emptyList()

                val calendar = Calendar.getInstance()
                calendar.add(Calendar.MONTH, -1)
                val oneMonthAgo = calendar.time

                val visibleRequests = allRequests.filter { request ->
                    val isFinalStatus = request.status == "Accettata" || request.status == "Rifiutata"

                    if (isFinalStatus) {
                        val updateDate = request.dataAggiornamentoStato?.toDate()
                        updateDate != null && updateDate.after(oneMonthAgo)
                    } else {
                        request.dataRichiesta.toDate().after(oneMonthAgo)
                    }
                }

                if (visibleRequests.isEmpty()) {
                    binding.rvAdoptionStatus.visibility = View.GONE
                    binding.tvAdoptionStatusTitle.visibility = View.GONE
                } else {
                    binding.rvAdoptionStatus.visibility = View.VISIBLE
                    binding.tvAdoptionStatusTitle.visibility = View.VISIBLE
                    binding.tvAdoptionStatusTitle.text = "Stato adozione:"
                    userAdoptionStatusAdapter.submitList(visibleRequests.sortedByDescending { it.dataRichiesta.toDate() })
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}