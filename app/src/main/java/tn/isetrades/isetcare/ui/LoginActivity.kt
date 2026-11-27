package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.ui.viewmodel.AuthEtat
import tn.isetrades.isetcare.ui.viewmodel.AuthViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** M01 · Connexion. La vue appelle AuthViewModel et observe son état. */
class LoginActivity : AppCompatActivity() {

    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory.de(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val email = findViewById<EditText>(R.id.email)
        val password = findViewById<EditText>(R.id.password)
        val error = findViewById<TextView>(R.id.error)
        val progress = findViewById<ProgressBar>(R.id.progress)
        val btnLogin = findViewById<View>(R.id.btnLogin)
        val server = findViewById<EditText>(R.id.server)
        val serverPanel = findViewById<View>(R.id.serverPanel)

        server.setText(authViewModel.serverUrl())
        findViewById<View>(R.id.btnServer).setOnClickListener {
            serverPanel.visibility = if (serverPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        findViewById<View>(R.id.btnRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        btnLogin.setOnClickListener {
            authViewModel.login(email.text.toString(), password.text.toString(), server.text.toString())
        }

        // Session déjà ouverte (jeton dans Room) ou connexion réussie -> écran principal.
        authViewModel.authenticatedUser.observe(this) { user ->
            if (user != null) {
                password.text.clear()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }

        authViewModel.etat.observe(this) { etat ->
            progress.visibility = if (etat is AuthEtat.Chargement) View.VISIBLE else View.GONE
            btnLogin.isEnabled = etat !is AuthEtat.Chargement
            afficherEtat(error, etat)
        }
    }
}
