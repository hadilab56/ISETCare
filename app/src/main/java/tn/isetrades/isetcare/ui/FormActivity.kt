package tn.isetrades.isetcare.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.local.EquipementEntity
import tn.isetrades.isetcare.ui.viewmodel.FormViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

val CATEGORIES = listOf("Informatique", "Réseau", "Audiovisuel", "Impression", "Climatisation", "Électricité", "Autre")

// creer (POST) ou modifier (PUT) une reclamation
class FormActivity : AppCompatActivity() {

    private val vm: FormViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private var equipements: List<EquipementEntity> = emptyList()

    // scan du qr code colle sur l'equipement -> equipement choisi automatiquement
    private val scanner = registerForActivityResult(ScanContract()) { result ->
        val contenu = result.contents ?: return@registerForActivityResult
        val position = vm.positionDuQr(contenu)
        if (position >= 0) {
            findViewById<Spinner>(R.id.equipement).setSelection(position)
            Toast.makeText(this, "Équipement reconnu : ${equipements[position].code}", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Équipement introuvable : $contenu", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_form)
        val id = intent.getLongExtra("id", 0L)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.title = if (id > 0) "Modifier la réclamation" else "Signaler une panne"
        toolbar.setNavigationOnClickListener { finish() }

        val spEquipement = findViewById<Spinner>(R.id.equipement)
        val spCategorie = findViewById<Spinner>(R.id.categorie)
        val spPriorite = findViewById<Spinner>(R.id.priorite)
        val description = findViewById<EditText>(R.id.description)
        spCategorie.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, CATEGORIES)
        spPriorite.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, PRIORITES.values.toList())
        spPriorite.setSelection(1)

        vm.equipements.observe(this) { liste ->
            equipements = liste
            spEquipement.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, liste)
            vm.reclamation.value?.let { r -> spEquipement.setSelection(liste.indexOfFirst { it.id == r.equipementId }.coerceAtLeast(0)) }
        }

        // modification : on pre-remplit le formulaire
        vm.reclamation.observe(this) { r ->
            if (r == null) return@observe
            description.setText(r.description)
            spCategorie.setSelection(CATEGORIES.indexOf(r.categorie).coerceAtLeast(0))
            spPriorite.setSelection(PRIORITES.keys.indexOf(r.priorite).coerceAtLeast(0))
            spEquipement.setSelection(equipements.indexOfFirst { it.id == r.equipementId }.coerceAtLeast(0))
            spEquipement.isEnabled = false
        }
        vm.charger(id)

        val btnScan = findViewById<android.view.View>(R.id.btnScan)
        btnScan.visibility = if (id > 0) android.view.View.GONE else android.view.View.VISIBLE
        btnScan.setOnClickListener {
            scanner.launch(ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("Placez le QR code de l'équipement dans le cadre")
                setBeepEnabled(false)
                setOrientationLocked(true)
            })
        }

        findViewById<android.view.View>(R.id.btnSave).setOnClickListener {
            val equipement = equipements.getOrNull(spEquipement.selectedItemPosition)
            vm.enregistrer(id, equipement?.id, description.text.toString(),
                CATEGORIES[spCategorie.selectedItemPosition], PRIORITES.keys.elementAt(spPriorite.selectedItemPosition))
        }

        vm.etat.observe(this) { afficherEtat(it, findViewById(R.id.progress), findViewById(R.id.error), findViewById(R.id.btnSave)) }
        vm.termine.observe(this) { fini ->
            if (fini) {
                Toast.makeText(this, "Réclamation enregistrée", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
