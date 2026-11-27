package tn.isetrades.isetcare.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import tn.isetrades.isetcare.R

/** Clé d'Intent : identifiant de l'équipement ou de la réclamation à afficher. */
const val EXTRA_ID = "id"

/** Ajoute un bloc « libellé + valeur » comme sur les maquettes. */
fun ViewGroup.addField(label: String, value: String, valueColor: Int? = null) {
    val v = LayoutInflater.from(context).inflate(R.layout.item_field, this, false)
    v.findViewById<TextView>(R.id.fieldLabel).text = label
    val tv = v.findViewById<TextView>(R.id.fieldValue)
    tv.text = value
    if (valueColor != null) tv.setTextColor(valueColor)
    addView(v)
}

/** Une ligne de liste : titre, sous-titre et pastille colorée facultative. */
data class Row(
    val id: Long,
    val title: String,
    val subtitle: String,
    val badge: String = "",
    val badgeColor: Int = 0
)

class RowAdapter(
    private val onLongClick: ((Row) -> Unit)? = null,
    private val onClick: (Row) -> Unit
) : RecyclerView.Adapter<RowAdapter.VH>() {

    private var rows: List<Row> = emptyList()

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.rowTitle)
        val subtitle: TextView = view.findViewById(R.id.rowSubtitle)
        val badge: TextView = view.findViewById(R.id.rowBadge)
    }

    fun submit(newRows: List<Row>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_row, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = rows.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = rows[position]
        holder.title.text = row.title
        holder.subtitle.text = row.subtitle
        if (row.badge.isEmpty()) {
            holder.badge.visibility = View.GONE
        } else {
            holder.badge.visibility = View.VISIBLE
            holder.badge.text = row.badge
            holder.badge.background.mutate().setTint(row.badgeColor)
        }
        holder.itemView.setOnClickListener { onClick(row) }
        holder.itemView.setOnLongClickListener {
            onLongClick?.invoke(row)
            onLongClick != null
        }
    }
}

/** Remplit un groupe de filtres (puces) ; [onChoix] reçoit l'index de la puce choisie. */
fun com.google.android.material.chip.ChipGroup.remplir(
    libelles: List<String>, selection: Int, onChoix: (Int) -> Unit
) {
    if (childCount != libelles.size) {
        removeAllViews()
        libelles.forEachIndexed { i, texte ->
            val chip = com.google.android.material.chip.Chip(context)
            chip.id = android.view.View.generateViewId()
            chip.text = texte
            chip.isCheckable = true
            chip.setOnClickListener { onChoix(i) }
            addView(chip)
        }
    } else {
        libelles.forEachIndexed { i, texte -> (getChildAt(i) as com.google.android.material.chip.Chip).text = texte }
    }
    (getChildAt(selection) as? com.google.android.material.chip.Chip)?.isChecked = true
}

/** Affiche les messages (Event) d'un ViewModel en Toast. */
fun androidx.lifecycle.LifecycleOwner.afficherMessages(
    context: android.content.Context,
    vm: tn.isetrades.isetcare.ui.viewmodel.BaseViewModel
) {
    vm.message.observe(this, tn.isetrades.isetcare.ui.viewmodel.EventObserver { texte ->
        android.widget.Toast.makeText(context, texte, android.widget.Toast.LENGTH_LONG).show()
    })
}

/** Message sous le formulaire de connexion / inscription : attente du serveur ou erreur. */
fun afficherEtat(zone: TextView, etat: tn.isetrades.isetcare.ui.viewmodel.AuthEtat) {
    when (etat) {
        is tn.isetrades.isetcare.ui.viewmodel.AuthEtat.Chargement -> {
            zone.text = "Connexion au serveur…"
            zone.setTextColor(zone.context.getColor(R.color.muted))
            zone.visibility = View.VISIBLE
        }
        is tn.isetrades.isetcare.ui.viewmodel.AuthEtat.Erreur -> {
            zone.text = etat.message
            zone.setTextColor(zone.context.getColor(R.color.danger))
            zone.visibility = View.VISIBLE
        }
        else -> zone.visibility = View.GONE
    }
}
