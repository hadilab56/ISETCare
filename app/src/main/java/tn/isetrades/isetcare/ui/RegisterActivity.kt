package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.ui.viewmodel.AuthEtat
import tn.isetrades.isetcare.ui.viewmodel.AuthViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** Inscription (Register) : crée un compte déclarant puis ouvre directement la session. */
class RegisterActivity : AppCompatActivity() {

    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory.de(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        val prenom = findViewById<EditText>(R.id.prenom)
        val nom = findViewById<EditText>(R.id.nom)
        val email = findViewById<EditText>(R.id.email)
        val departement = findViewById<EditText>(R.id.departement)
        val password = findViewById<EditText>(R.id.password)
        val confirmation = findViewById<EditText>(R.id.confirmation)
        val fonction = findViewById<RadioGroup>(R.id.fonction)
        val error = findViewById<TextView>(R.id.error)
        val progress = findViewById<ProgressBar>(R.id.progress)
        val btn = findViewById<View>(R.id.btnRegister)

        btn.setOnClickListener {
            authViewModel.register(
                prenom.text.toString(), nom.text.toString(), email.text.toString(),
                password.text.toString(), confirmation.text.toString(), departement.text.toString(),
                if (fonction.checkedRadioButtonId == R.id.fonctionPersonnel) "Personnel" else "Enseignant"
            )
        }

        // Erreurs de saisie, champ par champ
        authViewModel.erreursChamps.observe(this) { erreurs ->
            prenom.error = erreurs[AuthViewModel.CHAMP_PRENOM]
            nom.error = erreurs[AuthViewModel.CHAMP_NOM]
            email.error = erreurs[AuthViewModel.CHAMP_EMAIL]
            password.error = erreurs[AuthViewModel.CHAMP_MDP]
            confirmation.error = erreurs[AuthViewModel.CHAMP_CONFIRMATION]
        }

        authViewModel.etat.observe(this) { etat ->
            progress.visibility = if (etat is AuthEtat.Chargement) View.VISIBLE else View.GONE
            btn.isEnabled = etat !is AuthEtat.Chargement
            afficherEtat(error, etat)
        }

        // Compte créé : la session est ouverte, on va à l'écran principal.
        authViewModel.authenticatedUser.observe(this) { user ->
            if (user != null) {
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
        }
    }
}
