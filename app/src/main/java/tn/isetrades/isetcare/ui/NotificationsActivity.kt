package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.data.Formats
import tn.isetrades.isetcare.model.NotificationItem
import tn.isetrades.isetcare.ui.viewmodel.NotificationsViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/**
 * M06 · Notifications : affectation, statut, résolution et rappels de maintenance.
 * Toucher = ouvrir (et marquer lue) ; appui long = supprimer.
 */
class NotificationsActivity : AppCompatActivity() {

    private val vm: NotificationsViewModel by viewModels { ViewModelFactory.de(this) }
    private var notifications: List<NotificationItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }
        findViewById<TextView>(R.id.listTitle).text = "Notifications"
        findViewById<TextView>(R.id.listSubtitle).text =
            "Touchez pour ouvrir · appui long pour supprimer."

        val adapter = RowAdapter(onLongClick = { row -> confirmerSuppression(row.id) }) { row -> ouvrir(row.id) }
        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        vm.liste.observe(this) { items ->
            notifications = items
            adapter.submit(items.map { n ->
                Row(n.id, "${n.type} · ${Formats.jour(n.date)}", n.message,
                    if (n.lu) "" else "Nouveau", 0xFF2F6FED.toInt())
            })
            val empty = findViewById<TextView>(R.id.empty)
            empty.text = "Aucune notification."
            empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }
        afficherMessages(this, vm)
    }

    override fun onResume() {
        super.onResume()
        vm.rafraichir()
    }

    /** Ouvre la réclamation liée, ou la fiche de l'équipement pour un rappel. */
    private fun ouvrir(id: Long) {
        val n = notifications.firstOrNull { it.id == id } ?: return
        vm.marquerLue(n.id)
        if (n.reclamationId > 0) {
            startActivity(Intent(this, ReclamationActivity::class.java).putExtra(EXTRA_ID, n.reclamationId))
        } else if (n.equipementId > 0) {
            startActivity(Intent(this, EquipementActivity::class.java).putExtra(EXTRA_ID, n.equipementId))
        }
    }

    private fun confirmerSuppression(id: Long) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Supprimer cette notification ?")
            .setPositiveButton("Supprimer") { _, _ -> vm.supprimer(id) }
            .setNegativeButton("Annuler", null)
            .show()
    }
}
