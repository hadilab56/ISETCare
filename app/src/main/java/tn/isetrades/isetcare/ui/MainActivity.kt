package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.local.InterventionEntity
import tn.isetrades.isetcare.data.local.ReclamationEntity
import tn.isetrades.isetcare.data.local.UserEntity
import tn.isetrades.isetcare.databinding.ActivityMainBinding
import tn.isetrades.isetcare.databinding.ItemReclamationBinding
import tn.isetrades.isetcare.ui.viewmodel.AuthViewModel
import tn.isetrades.isetcare.ui.viewmodel.ReclamationsViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val STATUTS = mapOf("NOUVEAU" to "Nouvelle", "EN_COURS" to "En cours", "RESOLU" to "Résolue")
val PRIORITES = mapOf("FAIBLE" to "Faible", "MOYENNE" to "Moyenne", "ELEVEE" to "Élevée")

class MainActivity : AppCompatActivity() {

    private val auth: AuthViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private val vm: ReclamationsViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private lateinit var b: ActivityMainBinding
    private var user: UserEntity? = null
    private var interventions: List<InterventionEntity> = emptyList()
    private val adapter = ReclamationAdapter { ouvrir(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        setSupportActionBar(b.toolbar)

        b.list.layoutManager = LinearLayoutManager(this)
        b.list.adapter = adapter
        b.search.doAfterTextChanged { vm.rechercher(it.toString()) }
        b.fab.setOnClickListener { startActivity(Intent(this, FormActivity::class.java)) }

        (listOf<String?>(null) + STATUTS.keys).forEach { statut ->
            b.filtres.addView(Chip(this).apply {
                tag = statut
                isCheckable = true
                isChecked = statut == null
                setOnClickListener { vm.filtrer(statut) }
            })
        }

        // la session conditionne l'affichage
        auth.authenticatedUser.observe(this) { u ->
            if (u == null) {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            } else {
                user = u
                b.bonjour.text = "Bonjour ${u.nom}"
                b.fab.visibility = if (u.estDeclarant) View.VISIBLE else View.GONE
                b.sousTitre.text = if (u.estTechnicien) "Réclamations qui me sont affectées" else "Mes réclamations"
                invalidateOptionsMenu()
            }
        }
        vm.interventions.observe(this) { interventions = it }

        vm.liste.observe(this) { liste ->
            adapter.submit(liste)
            b.vide.visibility = if (liste.isEmpty()) View.VISIBLE else View.GONE
        }
        vm.compteurs.observe(this) { c ->
            for (i in 0 until b.filtres.childCount) {
                val chip = b.filtres.getChildAt(i) as Chip
                val statut = chip.tag as String?
                chip.text = "${statut?.let { STATUTS[it] } ?: "Toutes"} (${c[statut ?: "TOUS"] ?: 0})"
            }
        }
        vm.etat.observe(this) { e ->
            b.progress.visibility = if (e.chargement) View.VISIBLE else View.GONE
            e.erreur?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.rafraichir()
    }

    // nouvelle reclamation : on peut la modifier ou la supprimer ; sinon on affiche le detail
    private fun ouvrir(r: ReclamationEntity) {
        val details = "Statut : ${STATUTS[r.statut] ?: r.statut}\nCatégorie : ${r.categorie ?: "-"}\n" +
            "Priorité : ${PRIORITES[r.priorite] ?: r.priorite}\nDate : ${date(r.dateCreation)}\n\n${r.description}" +
            historique(r.id)
        val dialog = MaterialAlertDialogBuilder(this).setTitle("Réclamation ${r.numero ?: ""}").setMessage(details)
        val modifiable = r.statut == "NOUVEAU" && user?.estDeclarant == true && r.demandeurId == user?.id
        // technicien : il saisit une intervention tant que la panne n'est pas resolue
        val intervenir = user?.estTechnicien == true && r.statut != "RESOLU"
        when {
            modifiable -> {
                dialog.setPositiveButton("Modifier") { _, _ ->
                    startActivity(Intent(this, FormActivity::class.java).putExtra("id", r.id))
                }
                dialog.setNegativeButton("Supprimer") { _, _ -> confirmerSuppression(r) }
                dialog.setNeutralButton("Fermer", null)
            }
            intervenir -> {
                dialog.setPositiveButton("Saisir une intervention") { _, _ ->
                    startActivity(Intent(this, InterventionActivity::class.java)
                        .putExtra("reclamationId", r.id).putExtra("numero", r.numero))
                }
                dialog.setNegativeButton("Fermer", null)
            }
            else -> dialog.setPositiveButton("Fermer", null)
        }
        dialog.show()
    }

    private fun historique(reclamationId: Long): String {
        val liste = interventions.filter { it.reclamationId == reclamationId }
        if (liste.isEmpty()) return "\n\nAucune intervention."
        return "\n\nInterventions :\n" + liste.joinToString("\n") {
            "• ${date(it.dateDebut)} : ${it.diagnostic}" + if (it.resolu) " (résolu)" else ""
        }
    }

    private fun confirmerSuppression(r: ReclamationEntity) {
        MaterialAlertDialogBuilder(this)
            .setMessage("Supprimer cette réclamation ?")
            .setPositiveButton("Supprimer") { _, _ -> vm.supprimer(r.id) }
            .setNegativeButton("Annuler", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        menu.findItem(R.id.action_maintenances).isVisible = user?.estTechnicien == true
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_maintenances) {
            startActivity(Intent(this, MaintenancesActivity::class.java))
            return true
        }
        if (item.itemId == R.id.action_logout) {
            auth.logout()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}

fun date(ms: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date(ms))

class ReclamationAdapter(private val onClick: (ReclamationEntity) -> Unit) :
    RecyclerView.Adapter<ReclamationAdapter.VH>() {

    private var items: List<ReclamationEntity> = emptyList()

    class VH(val b: ItemReclamationBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(liste: List<ReclamationEntity>) {
        items = liste
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemReclamationBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val r = items[i]
        h.b.titre.text = "${r.numero ?: ""} · ${r.categorie ?: "Non classée"} · ${date(r.dateCreation)}"
        h.b.description.text = r.description
        h.b.statut.text = STATUTS[r.statut] ?: r.statut
        h.b.root.setOnClickListener { onClick(r) }
    }
}
