package tn.isetrades.isetcare.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.Formats
import tn.isetrades.isetcare.model.Priorite
import tn.isetrades.isetcare.model.Reclamation
import tn.isetrades.isetcare.model.StatutReclamation
import tn.isetrades.isetcare.ui.viewmodel.EventObserver
import tn.isetrades.isetcare.ui.viewmodel.ReclamationUi
import tn.isetrades.isetcare.ui.viewmodel.ReclamationViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/**
 * M05 · Réclamation : analyse IA et suivi Nouveau -> En cours -> Résolu.
 * Admin : affecter un technicien. Technicien : saisir l'intervention.
 * Déclarant : modifier ou supprimer tant qu'elle est « Nouveau ».
 */
class ReclamationActivity : AppCompatActivity() {

    private val vm: ReclamationViewModel by viewModels {
        ViewModelFactory.de(this, intent.getLongExtra(EXTRA_ID, 0L))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        vm.ui.observe(this) { ui -> if (ui != null) afficher(ui) }
        vm.techniciens.observe(this) { }   // garde la liste à jour pour la pop-up d'affectation
        vm.fermer.observe(this, EventObserver { finish() })
        afficherMessages(this, vm)
    }

    override fun onResume() {
        super.onResume()
        vm.rafraichir()
    }

    private fun afficher(ui: ReclamationUi) {
        val r = ui.reclamation
        val e = ui.equipement
        val demandeurConnecte = ui.utilisateur.role?.isDemandeur == true

        findViewById<TextView>(R.id.title).text = if (demandeurConnecte) "Ma réclamation" else "Réclamation"
        findViewById<TextView>(R.id.subtitle).text = when (r.statut) {
            StatutReclamation.RESOLU -> "Statut actuel : Résolu."
            StatutReclamation.EN_COURS -> "Statut actuel : En cours. Vous serez informé de la résolution."
            else -> "Statut actuel : Nouveau. En attente d'affectation à un technicien."
        }

        val fields = findViewById<LinearLayout>(R.id.fields)
        fields.removeAllViews()
        fields.addField(r.numero, "${e?.code ?: "?"} · ${r.description}")
        if (e != null) fields.addField("Équipement · Localisation", "${e.nom} · ${e.salle}")
        if (!demandeurConnecte && ui.demandeur != null) {
            fields.addField("Déclarée par", "${ui.demandeur.nom} · ${ui.demandeur.role?.label ?: ""}")
        }
        fields.addField(
            "Analyse IA",
            "Catégorie : ${r.categorie}\nPriorité : ${r.priorite.label} · Confiance : ${Formats.pourcent(r.confiance)}",
            r.priorite.couleur
        )

        // Suivi chronologique
        fields.addField("${Formats.jour(r.dateCreation)} · Nouveau", "Réclamation enregistrée")
        ui.technicien?.let {
            fields.addField("${Formats.jour(r.dateAffectation)} · En cours", "Technicien affecté : ${it.prenom()}")
        }
        for (i in ui.interventions) {
            fields.addField(
                "${Formats.jour(i.dateFin)} · Intervention",
                "Diagnostic : ${i.diagnostic}\nAction : ${i.action}\nCoût : ${Formats.dt(i.cout)}"
            )
        }
        if (r.statut == StatutReclamation.RESOLU) {
            fields.addField("Résolu", "Clôturée le ${Formats.date(r.dateResolution)}", StatutReclamation.RESOLU.couleur)
        } else {
            fields.addField("Résolu", "En attente de clôture")
        }
        afficherPhoto(r)

        // Actions selon le rôle (règles métier calculées par le ViewModel)
        val principal = findViewById<MaterialButton>(R.id.btnPrimary)
        val tertiaire = findViewById<MaterialButton>(R.id.btnTertiary)
        val danger = findViewById<MaterialButton>(R.id.btnDanger)
        principal.visibility = View.GONE
        when {
            ui.peutAffecter -> {
                principal.text = if (ui.technicien == null) "Affecter un technicien" else "Changer de technicien"
                principal.visibility = View.VISIBLE
                principal.setOnClickListener { choisirTechnicien(r) }
            }
            ui.peutIntervenir -> {
                principal.text = "Saisir mon intervention"
                principal.visibility = View.VISIBLE
                principal.setOnClickListener {
                    startActivity(Intent(this, InterventionActivity::class.java).putExtra(EXTRA_ID, r.id))
                }
            }
        }
        tertiaire.visibility = if (ui.peutModifier) View.VISIBLE else View.GONE
        tertiaire.text = "Modifier la réclamation"
        tertiaire.setOnClickListener { modifier(r) }
        danger.visibility = if (ui.peutModifier) View.VISIBLE else View.GONE
        danger.text = "Supprimer la réclamation"
        danger.setOnClickListener { confirmerSuppression(r) }

        val fiche = findViewById<MaterialButton>(R.id.btnSecondary)
        fiche.visibility = if (e != null) View.VISIBLE else View.GONE
        fiche.text = "Voir l'équipement"
        fiche.setOnClickListener {
            if (e != null) startActivity(Intent(this, EquipementActivity::class.java).putExtra(EXTRA_ID, e.id))
        }
    }

    private fun afficherPhoto(r: Reclamation) {
        val label = findViewById<TextView>(R.id.imageLabel)
        val image = findViewById<ImageView>(R.id.image)
        label.visibility = View.GONE
        image.visibility = View.GONE
        val uri = r.photoUri ?: return
        try {
            image.setImageURI(Uri.parse(uri))
            if (image.drawable != null) {
                label.text = "Photo jointe"
                label.visibility = View.VISIBLE
                image.visibility = View.VISIBLE
            }
        } catch (ex: Exception) {
            // Photo devenue inaccessible : on n'affiche rien.
        }
    }

    private fun choisirTechnicien(r: Reclamation) {
        val techniciens = vm.techniciens.value.orEmpty()
        if (techniciens.isEmpty()) {
            android.widget.Toast.makeText(this, "Aucun technicien disponible.", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val noms = techniciens.map { "${it.nom} · ${it.specialite ?: ""}" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Affecter ${r.numero}")
            .setItems(noms) { _, index -> vm.affecter(techniciens[index].id) }
            .setNegativeButton("Annuler", null)
            .show()
    }

    /** PUT : correction de la description et de la priorité. */
    private fun modifier(r: Reclamation) {
        val saisie = EditText(this)
        saisie.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        saisie.setText(r.description)
        val priorites = Priorite.values()
        var choix = priorites.indexOf(r.priorite).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("Modifier ${r.numero}")
            .setView(saisie)
            .setPositiveButton("Suivant") { _, _ ->
                MaterialAlertDialogBuilder(this)
                    .setTitle("Priorité")
                    .setSingleChoiceItems(priorites.map { it.label }.toTypedArray(), choix) { _, i -> choix = i }
                    .setPositiveButton("Enregistrer") { _, _ -> vm.modifier(saisie.text.toString(), priorites[choix]) }
                    .setNegativeButton("Annuler", null)
                    .show()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    /** DELETE, après confirmation. */
    private fun confirmerSuppression(r: Reclamation) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Supprimer ${r.numero} ?")
            .setMessage("La réclamation sera définitivement supprimée.")
            .setPositiveButton("Supprimer") { _, _ -> vm.supprimer() }
            .setNegativeButton("Annuler", null)
            .show()
    }
}
