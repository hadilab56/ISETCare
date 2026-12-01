package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.local.ReclamationEntity
import tn.isetrades.isetcare.data.local.UserEntity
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
    private var user: UserEntity? = null
    private val adapter = ReclamationAdapter { ouvrir(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))

        findViewById<RecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
        findViewById<EditText>(R.id.search).doAfterTextChanged { vm.rechercher(it.toString()) }
        val fab = findViewById<FloatingActionButton>(R.id.fab)
        fab.setOnClickListener { startActivity(Intent(this, FormActivity::class.java)) }

        // filtres par statut
        val chips = findViewById<ChipGroup>(R.id.filtres)
        (listOf<String?>(null) + STATUTS.keys).forEach { statut ->
            chips.addView(Chip(this).apply {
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
                findViewById<TextView>(R.id.bonjour).text = "Bonjour ${u.nom}"
                fab.visibility = if (u.estDeclarant) View.VISIBLE else View.GONE
            }
        }

        vm.liste.observe(this) { liste ->
            adapter.submit(liste)
            findViewById<View>(R.id.vide).visibility = if (liste.isEmpty()) View.VISIBLE else View.GONE
        }
        vm.compteurs.observe(this) { c ->
            for (i in 0 until chips.childCount) {
                val chip = chips.getChildAt(i) as Chip
                val statut = chip.tag as String?
                chip.text = "${statut?.let { STATUTS[it] } ?: "Toutes"} (${c[statut ?: "TOUS"] ?: 0})"
            }
        }
        vm.etat.observe(this) { e ->
            findViewById<View>(R.id.progress).visibility = if (e.chargement) View.VISIBLE else View.GONE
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
            "Priorité : ${PRIORITES[r.priorite] ?: r.priorite}\nDate : ${date(r.dateCreation)}\n\n${r.description}"
        val dialog = MaterialAlertDialogBuilder(this).setTitle("Réclamation ${r.numero ?: ""}").setMessage(details)
        val modifiable = r.statut == "NOUVEAU" && user?.estDeclarant == true && r.demandeurId == user?.id
        if (modifiable) {
            dialog.setPositiveButton("Modifier") { _, _ ->
                startActivity(Intent(this, FormActivity::class.java).putExtra("id", r.id))
            }
            dialog.setNegativeButton("Supprimer") { _, _ -> confirmerSuppression(r) }
            dialog.setNeutralButton("Fermer", null)
        } else {
            dialog.setPositiveButton("Fermer", null)
        }
        dialog.show()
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
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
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

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val titre: TextView = v.findViewById(R.id.titre)
        val description: TextView = v.findViewById(R.id.description)
        val statut: TextView = v.findViewById(R.id.statut)
    }

    fun submit(liste: List<ReclamationEntity>) {
        items = liste
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_reclamation, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val r = items[i]
        h.titre.text = "${r.numero ?: ""} · ${r.categorie ?: "Non classée"} · ${date(r.dateCreation)}"
        h.description.text = r.description
        h.statut.text = STATUTS[r.statut] ?: r.statut
        h.itemView.setOnClickListener { onClick(r) }
    }
}
