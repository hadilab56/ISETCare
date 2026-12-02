package tn.isetrades.isetcare.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.data.local.EquipementEntity
import tn.isetrades.isetcare.data.local.MaintenanceEntity
import tn.isetrades.isetcare.databinding.ActivityInterventionBinding
import tn.isetrades.isetcare.databinding.ActivityMaintenancesBinding
import tn.isetrades.isetcare.databinding.DialogRapportBinding
import tn.isetrades.isetcare.databinding.ItemMaintenanceBinding
import tn.isetrades.isetcare.ui.viewmodel.InterventionViewModel
import tn.isetrades.isetcare.ui.viewmodel.MaintenancesViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

// le technicien saisit ce qu'il a fait sur une reclamation (POST /api/mobile/interventions)
class InterventionActivity : AppCompatActivity() {

    private val vm: InterventionViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private lateinit var b: ActivityInterventionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityInterventionBinding.inflate(layoutInflater)
        setContentView(b.root)
        val reclamationId = intent.getLongExtra("reclamationId", 0L)

        b.toolbar.setNavigationOnClickListener { finish() }
        b.reclamation.text = "Réclamation ${intent.getStringExtra("numero") ?: ""}"

        b.btnSave.setOnClickListener {
            vm.enregistrer(reclamationId, b.diagnostic.text.toString(), b.action.text.toString(),
                b.cout.text.toString(), b.resolu.isChecked)
        }

        vm.etat.observe(this) { afficherEtat(it, b.progress, b.error, b.btnSave) }
        vm.termine.observe(this) { fini ->
            if (fini) {
                Toast.makeText(this, "Intervention enregistrée", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}

// maintenances preventives du technicien ; un clic = marquer realisee (PUT)
class MaintenancesActivity : AppCompatActivity() {

    private val vm: MaintenancesViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private lateinit var b: ActivityMaintenancesBinding
    private val adapter = MaintenanceAdapter { realiser(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMaintenancesBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.toolbar.setNavigationOnClickListener { finish() }

        b.list.layoutManager = LinearLayoutManager(this)
        b.list.adapter = adapter

        vm.equipements.observe(this) { liste -> adapter.equipements = liste.associateBy { it.id } }
        vm.liste.observe(this) { liste ->
            adapter.submit(liste)
            b.vide.visibility = if (liste.isEmpty()) View.VISIBLE else View.GONE
        }
        vm.etat.observe(this) { e ->
            b.progress.visibility = if (e.chargement) View.VISIBLE else View.GONE
            e.erreur?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
        }
        vm.rafraichir()
    }

    private fun realiser(m: MaintenanceEntity) {
        if (m.realisee) {
            MaterialAlertDialogBuilder(this).setTitle("Maintenance réalisée")
                .setMessage("Le ${date(m.dateRealisation)}\n\n${m.rapport ?: ""}")
                .setPositiveButton("Fermer", null).show()
            return
        }
        val d = DialogRapportBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(this)
            .setTitle("Marquer comme réalisée")
            .setView(d.root)
            .setPositiveButton("Valider") { _, _ -> vm.realiser(m.id, d.rapport.text.toString()) }
            .setNegativeButton("Annuler", null)
            .show()
    }
}

class MaintenanceAdapter(private val onClick: (MaintenanceEntity) -> Unit) :
    RecyclerView.Adapter<MaintenanceAdapter.VH>() {

    private var items: List<MaintenanceEntity> = emptyList()
    var equipements: Map<Long, EquipementEntity> = emptyMap()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    class VH(val b: ItemMaintenanceBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(liste: List<MaintenanceEntity>) {
        items = liste
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemMaintenanceBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val m = items[i]
        val e = equipements[m.equipementId]
        h.b.date.text = "Prévue le ${date(m.datePlanifiee).substringBefore(' ')}"
        h.b.statut.text = if (m.realisee) "Réalisée" else "À faire"
        h.b.equipement.text = e?.toString() ?: "Équipement #${m.equipementId}"
        h.b.titre.text = m.titre
        h.b.root.setOnClickListener { onClick(m) }
    }
}
