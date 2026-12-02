package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import tn.isetrades.isetcare.IsetCareApp
import tn.isetrades.isetcare.databinding.ActivityLoginBinding
import tn.isetrades.isetcare.databinding.ActivityRegisterBinding
import tn.isetrades.isetcare.ui.viewmodel.AuthViewModel
import tn.isetrades.isetcare.ui.viewmodel.Etat
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

class LoginActivity : AppCompatActivity() {

    private val vm: AuthViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private lateinit var b: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.server.setText(vm.serverUrl())

        b.btnServer.setOnClickListener {
            b.serverPanel.visibility = if (b.serverPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        b.btnRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        b.btnLogin.setOnClickListener {
            vm.login(b.email.text.toString(), b.password.text.toString(), b.server.text.toString())
        }

        // deja connecte (jeton dans Room) -> ecran principal
        vm.authenticatedUser.observe(this) { user ->
            if (user != null) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }
        vm.etat.observe(this) { afficherEtat(it, b.progress, b.error, b.btnLogin) }
    }
}

class RegisterActivity : AppCompatActivity() {

    private val vm: AuthViewModel by viewModels { ViewModelFactory(application as IsetCareApp) }
    private lateinit var b: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.toolbar.setNavigationOnClickListener { finish() }

        b.btnRegister.setOnClickListener {
            vm.register(
                b.prenom.text.toString(), b.nom.text.toString(), b.email.text.toString(),
                b.password.text.toString(), b.confirmation.text.toString(),
                if (b.fonctionPersonnel.isChecked) "Personnel" else "Enseignant"
            )
        }

        vm.authenticatedUser.observe(this) { user ->
            if (user != null) {
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                finish()
            }
        }
        vm.etat.observe(this) { afficherEtat(it, b.progress, b.error, b.btnRegister) }
    }
}

fun afficherEtat(etat: Etat, progress: ProgressBar, erreur: TextView, bouton: View) {
    progress.visibility = if (etat.chargement) View.VISIBLE else View.GONE
    bouton.isEnabled = !etat.chargement
    erreur.visibility = if (etat.erreur != null) View.VISIBLE else View.GONE
    erreur.text = etat.erreur
}
