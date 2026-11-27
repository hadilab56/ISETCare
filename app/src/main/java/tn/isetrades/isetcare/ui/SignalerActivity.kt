package tn.isetrades.isetcare.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.Formats
import tn.isetrades.isetcare.model.AnalyseIA
import tn.isetrades.isetcare.model.Priorite
import tn.isetrades.isetcare.ui.viewmodel.EventObserver
import tn.isetrades.isetcare.ui.viewmodel.SignalerViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/**
 * M04 · Signaler une panne.
 * Avant l'envoi, une pop-up affiche la suggestion de l'IA (catégorie + priorité) :
 * l'utilisateur l'accepte ou la corrige, puis la réclamation est enregistrée (POST).
 */
class SignalerActivity : AppCompatActivity() {

    private val vm: SignalerViewModel by viewModels {
        ViewModelFactory.de(this, intent.getLongExtra(EXTRA_ID, 0L))
    }
    private lateinit var description: EditText

    private val categories = listOf(
        "Réseau", "Informatique", "Audiovisuel", "Impression", "Climatisation", "Électricité", "Autre"
    )

    private val choisirPhoto =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (ex: SecurityException) {
                    // La photo reste lisible pendant cette session.
                }
                vm.choisirPhoto(uri.toString())
                afficherPhoto(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signaler)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }
        description = findViewById(R.id.description)
        val btnSend = findViewById<MaterialButton>(R.id.btnSend)

        findViewById<View>(R.id.btnPhoto).setOnClickListener { choisirPhoto.launch(arrayOf("image/*")) }
        btnSend.setOnClickListener {
            if (!vm.analyser(description.text.toString())) {
                description.error = "Décrivez la panne en au moins 10 caractères."
            }
        }

        vm.equipement.observe(this) { e ->
            findViewById<TextView>(R.id.equipement).text = if (e != null) "${e.code} · ${e.salle}" else ""
        }
        vm.occupe.observe(this) { texte ->
            btnSend.isEnabled = texte == null
            btnSend.text = texte ?: "Envoyer la réclamation"
        }
        vm.suggestion.observe(this, EventObserver { a -> suggestion(a) })
        vm.creee.observe(this, EventObserver { r ->
            MaterialAlertDialogBuilder(this)
                .setTitle("Réclamation envoyée")
                .setMessage("Réclamation ${r.numero} enregistrée.\n\nCatégorie : ${r.categorie}\nPriorité : ${r.priorite.label}")
                .setCancelable(false)
                .setPositiveButton("Suivre la réclamation") { _, _ ->
                    startActivity(Intent(this, ReclamationActivity::class.java).putExtra(EXTRA_ID, r.id))
                    finish()
                }
                .show()
        })
        afficherMessages(this, vm)
    }

    private fun afficherPhoto(uri: Uri) {
        val photo = findViewById<ImageView>(R.id.photo)
        photo.setImageURI(uri)
        photo.visibility = View.VISIBLE
        findViewById<TextView>(R.id.btnPhoto).text = "Changer la photo"
    }

    /** Pop-up de suggestion de l'IA. */
    private fun suggestion(a: AnalyseIA) {
        val texte = description.text.toString().trim()
        val source = when (a.source) {
            "gemini" -> "Gemini (IA)"
            "regles" -> "mots-clés (serveur)"
            else -> "mots-clés (hors ligne)"
        }
        val message = buildString {
            append("Catégorie : ${a.categorie}\n")
            append("Priorité : ${a.priorite.label}\n")
            append("Confiance : ${Formats.pourcent(a.confiance)}\n")
            if (a.explication.isNotBlank()) append("\n${a.explication}\n")
            append("\nAnalyse : $source")
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Suggestion de l'IA")
            .setMessage(message)
            .setPositiveButton("Accepter et envoyer") { _, _ -> vm.envoyer(texte, a) }
            .setNeutralButton("Modifier") { _, _ -> modifierCategorie(texte, a) }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun modifierCategorie(texte: String, a: AnalyseIA) {
        var choix = categories.indexOf(a.categorie).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("Catégorie")
            .setSingleChoiceItems(categories.toTypedArray(), choix) { _, i -> choix = i }
            .setPositiveButton("Suivant") { _, _ -> modifierPriorite(texte, a, categories[choix]) }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun modifierPriorite(texte: String, a: AnalyseIA, categorie: String) {
        val priorites = Priorite.values()
        var choix = priorites.indexOf(a.priorite).coerceAtLeast(0)
        MaterialAlertDialogBuilder(this)
            .setTitle("Priorité")
            .setSingleChoiceItems(priorites.map { it.label }.toTypedArray(), choix) { _, i -> choix = i }
            .setPositiveButton("Envoyer") { _, _ ->
                // Choix corrigé par l'utilisateur : confiance 100 %.
                vm.envoyer(texte, AnalyseIA(categorie, priorites[choix], 1.0, "utilisateur", ""))
            }
            .setNegativeButton("Annuler", null)
            .show()
    }
}
