package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.model.EtatEquipement
import tn.isetrades.isetcare.model.Role
import tn.isetrades.isetcare.ui.viewmodel.HomeViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** Accueil : indicateurs calculés selon le rôle + parc des équipements (recherche + filtre d'état). */
class HomeFragment : Fragment(R.layout.fragment_home) {

    private val vm: HomeViewModel by viewModels { ViewModelFactory.de(requireContext()) }

    /** Filtres d'état : « Tous » puis chaque état d'équipement. */
    private val etats: List<EtatEquipement?> = listOf(null) + EtatEquipement.values()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = RowAdapter { row ->
            startActivity(Intent(requireContext(), EquipementActivity::class.java).putExtra(EXTRA_ID, row.id))
        }
        val list = view.findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter

        view.findViewById<EditText>(R.id.search).doAfterTextChanged { vm.rechercher(it?.toString().orEmpty()) }
        view.findViewById<View>(R.id.filtresScroll).visibility = View.VISIBLE
        val filtres = view.findViewById<ChipGroup>(R.id.filtres)

        vm.ui.observe(viewLifecycleOwner) { ui ->
            ui ?: return@observe
            val user = ui.utilisateur
            view.findViewById<TextView>(R.id.homeTitle).text = "Bonjour ${user.prenom()}"
            view.findViewById<TextView>(R.id.homeRole).text = when (user.role) {
                Role.TECHNICIEN -> "Technicien · ${user.specialite ?: ""}"
                Role.ADMINISTRATEUR -> "Administrateur · vue globale du parc"
                else -> "${user.role?.label ?: ""} · scannez un équipement pour signaler une panne"
            }
            val ids = listOf(R.id.stat1 to R.id.stat1Label, R.id.stat2 to R.id.stat2Label, R.id.stat3 to R.id.stat3Label)
            ui.indicateurs.zip(ids).forEach { (ind, id) ->
                view.findViewById<TextView>(id.first).text = ind.valeur
                view.findViewById<TextView>(id.second).text = ind.libelle
            }
            filtres.remplir(
                etats.map { it?.label ?: "Tous" }, etats.indexOf(ui.filtreEtat)
            ) { i -> vm.filtrerEtat(etats[i]) }
            adapter.submit(ui.equipements.map { e ->
                Row(e.id, "${e.code} · ${e.nom}", "${e.marque} ${e.modele} · ${e.salle}", e.etat.label, e.etat.couleur)
            })
        }
        viewLifecycleOwner.afficherMessages(requireContext(), vm)
    }

    override fun onResume() {
        super.onResume()
        vm.rafraichir()   // GET API -> Room -> l'écran se met à jour tout seul
    }
}
