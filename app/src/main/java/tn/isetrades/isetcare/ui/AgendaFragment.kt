package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.Formats
import tn.isetrades.isetcare.model.Role
import tn.isetrades.isetcare.ui.viewmodel.AgendaViewModel
import tn.isetrades.isetcare.ui.viewmodel.EtatMaintenance
import tn.isetrades.isetcare.ui.viewmodel.LigneMaintenance
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** M08 · Mon agenda : maintenances préventives planifiées, rappels et retards. */
class AgendaFragment : Fragment(R.layout.fragment_list) {

    private val vm: AgendaViewModel by viewModels { ViewModelFactory.de(requireContext()) }
    private var lignes: List<LigneMaintenance> = emptyList()
    private var technicienConnecte = 0L

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = RowAdapter { row -> ouvrir(row.id) }
        val list = view.findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter

        vm.ui.observe(viewLifecycleOwner) { ui ->
            ui ?: return@observe
            val technicien = ui.utilisateur.role == Role.TECHNICIEN
            technicienConnecte = if (technicien) ui.utilisateur.id else 0L
            lignes = ui.lignes
            view.findViewById<TextView>(R.id.listTitle).text = if (technicien) "Mon agenda" else "Agenda de maintenance"
            view.findViewById<TextView>(R.id.listSubtitle).text =
                if (ui.enRetard > 0) "${ui.enRetard} maintenance(s) en retard. Touchez pour la clôturer."
                else "Maintenances à venir. Les rappels précèdent les entretiens."

            adapter.submit(ui.lignes.map { l ->
                val m = l.maintenance
                val detail = buildString {
                    append("${l.equipement?.code ?: "?"} · ${m.titre}")
                    l.equipement?.let { append("\n${it.salle}") }
                    if (!technicien && l.technicien != null) append(" · ${l.technicien.prenom()}")
                    if (m.periodiciteJours > 0) append(" · tous les ${m.periodiciteJours} j")
                }
                Row(m.id, Formats.jourHeure(m.datePlanifiee), detail, l.etat.label, l.etat.couleur)
            })
            val empty = view.findViewById<TextView>(R.id.empty)
            empty.text = "Aucune maintenance planifiée."
            empty.visibility = if (ui.lignes.isEmpty()) View.VISIBLE else View.GONE
        }
        viewLifecycleOwner.afficherMessages(requireContext(), vm)
    }

    override fun onResume() {
        super.onResume()
        vm.rafraichir()
    }

    /** Le technicien concerné clôture la maintenance ; les autres ouvrent la fiche. */
    private fun ouvrir(maintenanceId: Long) {
        val l = lignes.firstOrNull { it.maintenance.id == maintenanceId } ?: return
        val m = l.maintenance
        if (technicienConnecte != 0L && m.technicienId == technicienConnecte && l.etat != EtatMaintenance.REALISEE) {
            val rapport = EditText(requireContext())
            rapport.hint = "Rapport de maintenance"
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(m.titre)
                .setMessage("Marquer cette maintenance comme réalisée ?")
                .setView(rapport)
                .setPositiveButton("Réalisée") { _, _ -> vm.realiser(m.id, rapport.text.toString()) }
                .setNeutralButton("Voir l'équipement") { _, _ -> ouvrirFiche(m.equipementId) }
                .setNegativeButton("Annuler", null)
                .show()
        } else {
            ouvrirFiche(m.equipementId)
        }
    }

    private fun ouvrirFiche(equipementId: Long) {
        startActivity(Intent(requireContext(), EquipementActivity::class.java).putExtra(EXTRA_ID, equipementId))
    }
}
