package tn.tp.partaj

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import tn.tp.partaj.data.Groupe
import tn.tp.partaj.data.Resultat
import tn.tp.partaj.ui.GroupesViewModel
import tn.tp.partaj.ui.appliquerMarges

/**
 * Point d'entrée (MAIN/LAUNCHER) : liste des groupes et création d'un groupe.
 * Un clic sur un groupe ouvre GroupeActivity en lui transmettant l'identifiant du groupe.
 */
class MainActivity : AppCompatActivity() {

    private val vm: GroupesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.racine).appliquerMarges()

        val saisie = findViewById<TextInputEditText>(R.id.etNomGroupe)
        val champ = findViewById<TextInputLayout>(R.id.tilNomGroupe)
        val btnCreer = findViewById<Button>(R.id.btnCreerGroupe)

        saisie.doAfterTextChanged { champ.error = null }
        btnCreer.setOnClickListener {
            vm.creerGroupe(saisie.text.toString()) { resultat ->
                when (resultat) {
                    is Resultat.Ok -> {
                        saisie.text?.clear()
                        champ.error = null
                    }
                    is Resultat.Erreur -> champ.error = getString(resultat.message)
                }
            }
        }
        saisie.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) {
                btnCreer.performClick()
                true
            } else false
        }

        vm.groupes.observe(this) { afficherGroupes(it) }
    }

    private fun afficherGroupes(groupes: List<Groupe>) {
        val liste = findViewById<LinearLayout>(R.id.listeGroupes)
        liste.removeAllViews()
        findViewById<TextView>(R.id.tvAucunGroupe).visibility =
            if (groupes.isEmpty()) View.VISIBLE else View.GONE

        for (groupe in groupes) {
            val ligne = LayoutInflater.from(this).inflate(R.layout.item_groupe, liste, false)
            ligne.findViewById<TextView>(R.id.tvNomGroupe).text = groupe.nom
            ligne.setOnClickListener {
                // Transfert de données entre deux écrans : l'identifiant et le nom du groupe
                val intent = Intent(this, GroupeActivity::class.java)
                    .putExtra(GroupeActivity.EXTRA_GROUPE_ID, groupe.id)
                    .putExtra(GroupeActivity.EXTRA_GROUPE_NOM, groupe.nom)
                startActivity(intent)
            }
            ligne.findViewById<ImageButton>(R.id.btnSupprimerGroupe).setOnClickListener {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.dialogue_supprimer_groupe_titre)
                    .setMessage(getString(R.string.dialogue_supprimer_groupe_message, groupe.nom))
                    .setNegativeButton(R.string.annuler, null)
                    .setPositiveButton(R.string.supprimer) { _, _ -> vm.supprimerGroupe(groupe) }
                    .show()
            }
            liste.addView(ligne)
        }
    }
}
