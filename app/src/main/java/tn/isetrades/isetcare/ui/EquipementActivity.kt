package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.Formats
import tn.isetrades.isetcare.ui.viewmodel.EquipementViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** M03 · Fiche équipement : identité, état, QR Code, historique et avis de l'IA. */
class EquipementActivity : AppCompatActivity() {

    private val vm: EquipementViewModel by viewModels {
        ViewModelFactory.de(this, intent.getLongExtra(EXTRA_ID, 0L))
    }
    private var qrAffiche: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        vm.ui.observe(this) { ui ->
            ui ?: return@observe
            val e = ui.equipement
            findViewById<TextView>(R.id.title).text = "Fiche équipement"
            findViewById<TextView>(R.id.subtitle).text = "${e.code} · équipement identifié par son QR Code."

            val fields = findViewById<LinearLayout>(R.id.fields)
            fields.removeAllViews()
            fields.addField("Nom · Type", "${e.nom} · ${e.type}")
            fields.addField("Marque · Modèle", "${e.marque} · ${e.modele}")
            fields.addField("Inventaire · Localisation", "${e.inventaire} · ${e.salle}")
            fields.addField("N° de série", e.numeroSerie.orEmpty())
            fields.addField("État", e.etat.label, e.etat.couleur)
            fields.addField(
                "Acquisition · Coût de remplacement",
                "${Formats.date(e.dateAcquisition)} · ${Formats.dt(e.coutAcquisition)}"
            )

            // Historique et aide à la décision (calcul métier dans le ViewModel)
            val ev = ui.evaluation
            fields.addField(
                "Historique",
                "${ev.pannes12Mois} panne(s) sur 12 mois · ${ev.interventions} intervention(s)\n" +
                    "Coût cumulé des réparations : ${Formats.dt(ev.coutCumule)}"
            )
            fields.addField("Recommandation de l'IA", "${ev.decision.label} — ${ev.motif}", ev.decision.couleur)
            for (r in ui.dernieresReclamations) {
                fields.addField("${r.numero} · ${Formats.date(r.dateCreation)} · ${r.statut.label}", r.description)
            }

            afficherQr(e.code)

            // Seuls le professeur et le personnel déclarent une panne.
            val signaler = findViewById<MaterialButton>(R.id.btnPrimary)
            signaler.visibility = if (ui.peutSignaler) View.VISIBLE else View.GONE
            signaler.text = "Signaler une panne"
            signaler.setOnClickListener {
                startActivity(Intent(this, SignalerActivity::class.java).putExtra(EXTRA_ID, e.id))
            }
        }
        afficherMessages(this, vm)
    }

    override fun onResume() {
        super.onResume()
        vm.rafraichir()
    }

    /** QR Code à imprimer et coller sur l'équipement (généré une seule fois). */
    private fun afficherQr(code: String) {
        if (code == qrAffiche) return
        val label = findViewById<TextView>(R.id.imageLabel)
        val image = findViewById<ImageView>(R.id.image)
        try {
            image.setImageBitmap(BarcodeEncoder().encodeBitmap(code, BarcodeFormat.QR_CODE, 400, 400))
            label.text = "QR Code de l'équipement"
            label.visibility = View.VISIBLE
            image.visibility = View.VISIBLE
            qrAffiche = code
        } catch (ex: Exception) {
            label.visibility = View.GONE
            image.visibility = View.GONE
        }
    }
}
