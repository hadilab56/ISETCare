package tn.isetrades.isetcare.ui

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.switchmaterial.SwitchMaterial
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.Formats
import tn.isetrades.isetcare.ui.viewmodel.EventObserver
import tn.isetrades.isetcare.ui.viewmodel.InterventionViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** M07 · Mon intervention : diagnostic, action, résultat et coût (POST). */
class InterventionActivity : AppCompatActivity() {

    private val vm: InterventionViewModel by viewModels {
        ViewModelFactory.de(this, intent.getLongExtra(EXTRA_ID, 0L))
    }
    private var debut = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_intervention)
        debut = savedInstanceState?.getLong("debut") ?: System.currentTimeMillis()

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }
        findViewById<TextView>(R.id.debut).text = Formats.heureDate(debut)

        val diagnostic = findViewById<EditText>(R.id.diagnostic)
        val action = findViewById<EditText>(R.id.action)
        val cout = findViewById<EditText>(R.id.cout)
        val resolu = findViewById<SwitchMaterial>(R.id.resolu)
        val btnSave = findViewById<View>(R.id.btnSave)

        vm.ui.observe(this) { ui ->
            ui ?: return@observe
            val e = ui.equipement
            findViewById<TextView>(R.id.mission).text =
                "${ui.reclamation.numero} · ${e?.code ?: "?"} · ${e?.salle ?: ""}\n${ui.reclamation.description}"
        }
        vm.chargement.observe(this) { btnSave.isEnabled = !it }
        vm.termine.observe(this, EventObserver { finish() })
        afficherMessages(this, vm)

        btnSave.setOnClickListener {
            val erreurs = vm.enregistrer(
                diagnostic.text.toString(), action.text.toString(), cout.text.toString(), resolu.isChecked, debut
            )
            diagnostic.error = erreurs["diagnostic"]
            action.error = erreurs["action"]
            cout.error = erreurs["cout"]
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("debut", debut)
    }
}
