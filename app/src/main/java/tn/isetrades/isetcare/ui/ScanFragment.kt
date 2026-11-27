package tn.isetrades.isetcare.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import tn.isetrades.isetcare.R
import tn.isetrades.isetcare.ui.viewmodel.EventObserver
import tn.isetrades.isetcare.ui.viewmodel.ScanViewModel
import tn.isetrades.isetcare.ui.viewmodel.ViewModelFactory

/** M02 · Scanner un QR Code (ou saisir le code à la main, utile sur émulateur). */
class ScanFragment : Fragment(R.layout.fragment_scan) {

    private val vm: ScanViewModel by viewModels { ViewModelFactory.de(requireContext()) }
    private lateinit var code: EditText

    private val scanner = registerForActivityResult(ScanContract()) { result ->
        val contenu = result.contents ?: return@registerForActivityResult
        code.setText(contenu.trim())
        vm.chercher(contenu, ouvrir = true)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        code = view.findViewById(R.id.code)
        val status = view.findViewById<TextView>(R.id.scanStatus)

        val lancerScan = View.OnClickListener {
            val options = ScanOptions()
            options.setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            options.setPrompt("Placez le QR Code de l'équipement dans le cadre")
            options.setBeepEnabled(false)
            options.setOrientationLocked(true)
            scanner.launch(options)
        }
        view.findViewById<View>(R.id.qrPanel).setOnClickListener(lancerScan)
        view.findViewById<View>(R.id.btnScan).setOnClickListener(lancerScan)
        view.findViewById<View>(R.id.btnOpen).setOnClickListener {
            vm.chercher(code.text.toString(), ouvrir = true)
        }

        vm.statut.observe(viewLifecycleOwner) { status.text = it }
        vm.trouve.observe(viewLifecycleOwner, EventObserver { e ->
            startActivity(Intent(requireContext(), EquipementActivity::class.java).putExtra(EXTRA_ID, e.id))
        })
        viewLifecycleOwner.afficherMessages(requireContext(), vm)
    }
}
