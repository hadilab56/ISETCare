package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.ui.viewmodel.AuthViewModel
import tn.isetrades.isetcare.ui.viewmodel.NotificationsViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/**
 * Écran principal. L'affichage est conditionné par la session :
 * authViewModel.authenticatedUser.observe(...) renvoie à la connexion dès que l'utilisateur
 * se déconnecte ou que son jeton expire (401).
 */
class MainActivity : AppCompatActivity() {

    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory.de(this) }
    private val notificationsViewModel: NotificationsViewModel by viewModels { ViewModelFactory.de(this) }
    private var nonLues = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))

        authViewModel.authenticatedUser.observe(this) { user ->
            if (user == null) {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }

        // Nombre de notifications non lues dans le titre du menu
        notificationsViewModel.nonLues.observe(this) { n ->
            nonLues = n
            invalidateOptionsMenu()
        }

        val nav = findViewById<BottomNavigationView>(R.id.bottomNav)
        nav.setOnItemSelectedListener { item ->
            show(item.itemId)
            true
        }
        if (savedInstanceState == null) show(R.id.nav_home)
    }

    override fun onResume() {
        super.onResume()
        notificationsViewModel.rafraichir()
    }

    private fun show(itemId: Int) {
        val fragment: Fragment = when (itemId) {
            R.id.nav_scan -> ScanFragment()
            R.id.nav_suivi -> SuiviFragment()
            R.id.nav_agenda -> AgendaFragment()
            else -> HomeFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        menu.findItem(R.id.action_notifications)?.let { item ->
            item.title = if (nonLues > 0) "Notifications ($nonLues)" else "Notifications"
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_notifications -> {
                startActivity(Intent(this, NotificationsActivity::class.java))
                true
            }
            R.id.action_logout -> {
                authViewModel.logout()   // la session devient null -> observer -> LoginActivity
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
