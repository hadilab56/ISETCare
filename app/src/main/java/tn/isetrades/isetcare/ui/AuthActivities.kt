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
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.ui.viewmodel.AuthViewModel
import tn.isetrades.isetcare.ui.viewmodel.Etat
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

class LoginActivity : AppCompatActivity() {

    private val vm: AuthViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val email = findViewById<EditText>(R.id.email)
        val password = findViewById<EditText>(R.id.password)
        val server = findViewById<EditText>(R.id.server)
        val panel = findViewById<View>(R.id.serverPanel)
        server.setText(vm.serverUrl())

        findViewById<View>(R.id.btnServer).setOnClickListener {
            panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        findViewById<View>(R.id.btnRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        findViewById<View>(R.id.btnLogin).setOnClickListener {
            vm.login(email.text.toString(), password.text.toString(), server.text.toString())
        }

        // deja connecte (jeton dans Room) -> ecran principal
        vm.authenticatedUser.observe(this) { user ->
            if (user != null) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }
        vm.etat.observe(this) { afficherEtat(it, findViewById(R.id.progress), findViewById(R.id.error), findViewById(R.id.btnLogin)) }
    }
}

class RegisterActivity : AppCompatActivity() {

    private val vm: AuthViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        val fonction = findViewById<RadioGroup>(R.id.fonction)
        findViewById<View>(R.id.btnRegister).setOnClickListener {
            vm.register(
                texte(R.id.prenom), texte(R.id.nom), texte(R.id.email),
                texte(R.id.password), texte(R.id.confirmation),
                if (fonction.checkedRadioButtonId == R.id.fonctionPersonnel) "Personnel" else "Enseignant"
            )
        }

        vm.authenticatedUser.observe(this) { user ->
            if (user != null) {
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                finish()
            }
        }
        vm.etat.observe(this) { afficherEtat(it, findViewById(R.id.progress), findViewById(R.id.error), findViewById(R.id.btnRegister)) }
    }

    private fun texte(id: Int) = findViewById<EditText>(id).text.toString()
}

fun afficherEtat(etat: Etat, progress: ProgressBar, erreur: TextView, bouton: View) {
    progress.visibility = if (etat.chargement) View.VISIBLE else View.GONE
    bouton.isEnabled = !etat.chargement
    erreur.visibility = if (etat.erreur != null) View.VISIBLE else View.GONE
    erreur.text = etat.erreur
}
