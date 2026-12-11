package tn.tp.partaj

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.appbar.MaterialToolbar
import tn.tp.partaj.metier.Montant
import tn.tp.partaj.ui.EtatGroupe
import tn.tp.partaj.ui.GroupeVMFactory
import tn.tp.partaj.ui.GroupeViewModel
import tn.tp.partaj.ui.appliquerMarges

/**
 * Remboursements proposés pour équilibrer le groupe ; « Marquer comme réglé » enregistre
 * le remboursement, ce qui met immédiatement les soldes à jour.
 */
class RemboursementsActivity : AppCompatActivity() {

    private lateinit var vm: GroupeViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_remboursements)
        findViewById<View>(R.id.racine).appliquerMarges()

        val groupeId = intent.getLongExtra(GroupeActivity.EXTRA_GROUPE_ID, 0L)
        if (groupeId == 0L) {
            finish()
            return
        }
        vm = ViewModelProvider(this, GroupeVMFactory(application, groupeId))[GroupeViewModel::class.java]

        val barre = findViewById<MaterialToolbar>(R.id.toolbar)
        val nom = intent.getStringExtra(GroupeActivity.EXTRA_GROUPE_NOM)
        barre.title = if (nom == null) getString(R.string.titre_remboursements)
        else getString(R.string.titre_remboursements_groupe, nom)
        barre.setNavigationOnClickListener { finish() }

        vm.etat.observe(this) { afficher(it) }
    }

    private fun afficher(etat: EtatGroupe) {
        val message = findViewById<TextView>(R.id.tvEquilibre)
        val liste = findViewById<LinearLayout>(R.id.listeVirements)
        liste.removeAllViews()

        if (etat.virements.isEmpty()) {
            message.visibility = View.VISIBLE
            message.setText(if (etat.nbDepensesTotal == 0) R.string.rembs_aucune_depense else R.string.rembs_equilibre)
        } else {
            message.visibility = View.GONE
        }

        for (ligne in etat.virements) {
            val vue = LayoutInflater.from(this).inflate(R.layout.item_virement, liste, false)
            vue.findViewById<TextView>(R.id.tvVirTexte).text = getString(
                R.string.virement_texte, ligne.deNom, Montant.formater(ligne.virement.montant), ligne.versNom
            )
            vue.findViewById<Button>(R.id.btnRegle).setOnClickListener { vm.marquerRegle(ligne.virement) }
            liste.addView(vue)
        }

        val listeRegles = findViewById<LinearLayout>(R.id.listeRegles)
        listeRegles.removeAllViews()
        findViewById<TextView>(R.id.tvTitreRegles).visibility =
            if (etat.reglements.isEmpty()) View.GONE else View.VISIBLE
        for (ligne in etat.reglements) {
            val texte = TextView(this)
            texte.setPadding(0, 8, 0, 8)
            texte.textSize = 15f
            texte.setTextColor(getColor(R.color.texte))
            texte.text = getString(
                R.string.regle_texte, ligne.deNom, Montant.formater(ligne.reglement.montantMillimes), ligne.versNom
            )
            listeRegles.addView(texte)
        }
    }
}
