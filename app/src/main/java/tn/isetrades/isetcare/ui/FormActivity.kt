package tn.isetrades.isetcare.ui

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.data.local.EquipementEntity
import tn.isetrades.isetcare.databinding.ActivityFormBinding
import tn.isetrades.isetcare.ui.viewmodel.FormViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

val CATEGORIES = listOf("Informatique", "Réseau", "Audiovisuel", "Impression", "Climatisation", "Électricité", "Autre")

// creer (POST) ou modifier (PUT) une reclamation
class FormActivity : AppCompatActivity() {

    private val vm: FormViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private lateinit var b: ActivityFormBinding
    private var equipements: List<EquipementEntity> = emptyList()

    // scan du qr code colle sur l'equipement -> equipement choisi automatiquement
    private val scanner = registerForActivityResult(ScanContract()) { result ->
        val contenu = result.contents ?: return@registerForActivityResult
        val position = vm.positionDuQr(contenu)
        if (position >= 0) {
            b.equipement.setSelection(position)
            Toast.makeText(this, "Équipement reconnu : ${equipements[position].code}", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Équipement introuvable : $contenu", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityFormBinding.inflate(layoutInflater)
        setContentView(b.root)
        val id = intent.getLongExtra("id", 0L)

        b.toolbar.title = if (id > 0) "Modifier la réclamation" else "Signaler une panne"
        b.toolbar.setNavigationOnClickListener { finish() }

        b.categorie.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, CATEGORIES)
        b.priorite.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, PRIORITES.values.toList())
        b.priorite.setSelection(1)

        vm.equipements.observe(this) { liste ->
            equipements = liste
            b.equipement.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, liste)
            vm.reclamation.value?.let { r -> b.equipement.setSelection(liste.indexOfFirst { it.id == r.equipementId }.coerceAtLeast(0)) }
        }

        // modification : on pre-remplit le formulaire
        vm.reclamation.observe(this) { r ->
            if (r == null) return@observe
            b.description.setText(r.description)
            b.categorie.setSelection(CATEGORIES.indexOf(r.categorie).coerceAtLeast(0))
            b.priorite.setSelection(PRIORITES.keys.indexOf(r.priorite).coerceAtLeast(0))
            b.equipement.setSelection(equipements.indexOfFirst { it.id == r.equipementId }.coerceAtLeast(0))
            b.equipement.isEnabled = false
        }
        vm.charger(id)

        b.btnScan.visibility = if (id > 0) View.GONE else View.VISIBLE
        b.btnScan.setOnClickListener {
            scanner.launch(ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("Placez le QR code de l'équipement dans le cadre")
                setBeepEnabled(false)
                setOrientationLocked(true)
            })
        }

        b.btnSave.setOnClickListener {
            val equipement = equipements.getOrNull(b.equipement.selectedItemPosition)
            vm.enregistrer(id, equipement?.id, b.description.text.toString(),
                CATEGORIES[b.categorie.selectedItemPosition], PRIORITES.keys.elementAt(b.priorite.selectedItemPosition))
        }

        vm.etat.observe(this) { afficherEtat(it, b.progress, b.error, b.btnSave) }
        vm.termine.observe(this) { fini ->
            if (fini) {
                Toast.makeText(this, "Réclamation enregistrée", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
