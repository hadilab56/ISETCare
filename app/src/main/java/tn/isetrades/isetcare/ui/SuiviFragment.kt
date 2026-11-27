package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.Formats
import tn.isetrades.isetcare.model.Role
import tn.isetrades.isetcare.model.StatutReclamation
import tn.isetrades.isetcare.ui.viewmodel.SuiviViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** Suivi : mes réclamations (demandeur), mes missions (technicien) ou tout (admin), avec filtres. */
class SuiviFragment : Fragment(R.layout.fragment_list) {

    private val vm: SuiviViewModel by viewModels { ViewModelFactory.de(requireContext()) }

    /** Puces : Tous, chaque statut, puis « Tri par priorité ». */
    private val statuts: List<StatutReclamation?> = listOf(null) + StatutReclamation.values()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = RowAdapter { row ->
            startActivity(Intent(requireContext(), ReclamationActivity::class.java).putExtra(EXTRA_ID, row.id))
        }
        val list = view.findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter
        view.findViewById<View>(R.id.filtresScroll).visibility = View.VISIBLE
        val filtres = view.findViewById<ChipGroup>(R.id.filtres)

        vm.ui.observe(viewLifecycleOwner) { ui ->
            ui ?: return@observe
            val (titre, sousTitre) = when (ui.utilisateur.role) {
                Role.TECHNICIEN -> "Mes missions" to "Réclamations qui vous sont affectées."
                Role.ADMINISTRATEUR -> "Réclamations" to "Touchez une réclamation pour affecter un technicien."
                else -> "Mes réclamations" to "Suivez la prise en charge de vos signalements."
            }
            view.findViewById<TextView>(R.id.listTitle).text = titre
            view.findViewById<TextView>(R.id.listSubtitle).text = sousTitre

            // Filtres dynamiques avec compteurs, + tri par priorité
            val libelles = statuts.map { s -> "${s?.label ?: "Tous"} (${ui.compteurs[s] ?: 0})" } +
                (if (ui.triPriorite) "Tri : priorité ✓" else "Tri : priorité")
            filtres.remplir(libelles, statuts.indexOf(ui.filtre)) { i ->
                if (i < statuts.size) vm.filtrer(statuts[i]) else vm.trierParPriorite(!ui.triPriorite)
            }
            // La puce de tri n'est pas un filtre : on garde le filtre de statut sélectionné.
            (filtres.getChildAt(statuts.size) as? com.google.android.material.chip.Chip)?.isCheckable = false

            adapter.submit(ui.lignes.map { (r, e) ->
                val cible = if (e != null) "${e.code} · ${e.salle}" else "Équipement supprimé"
                Row(
                    r.id, "${r.numero} · $cible",
                    "${r.description}\n${Formats.jour(r.dateCreation)} · ${r.categorie} · priorité ${r.priorite.label}",
                    r.statut.label, r.statut.couleur
                )
            })
            val empty = view.findViewById<TextView>(R.id.empty)
            empty.text = "Aucune réclamation pour ce filtre."
            empty.visibility = if (ui.lignes.isEmpty()) View.VISIBLE else View.GONE
        }
        viewLifecycleOwner.afficherMessages(requireContext(), vm)
    }

    override fun onResume() {
        super.onResume()
        vm.rafraichir()
    }
}
