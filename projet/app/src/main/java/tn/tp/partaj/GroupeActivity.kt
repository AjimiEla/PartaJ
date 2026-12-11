package tn.tp.partaj

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import tn.tp.partaj.data.Membre
import tn.tp.partaj.data.Resultat
import tn.tp.partaj.metier.Categories
import tn.tp.partaj.metier.Montant
import tn.tp.partaj.ui.EtatGroupe
import tn.tp.partaj.ui.GroupeVMFactory
import tn.tp.partaj.ui.GroupeViewModel
import tn.tp.partaj.ui.appliquerMarges
import tn.tp.partaj.ui.configurer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Écran d'un groupe : membres, soldes, dépenses (avec filtres) et accès aux autres écrans.
 * Il reçoit l'identifiant du groupe par l'Intent.
 */
class GroupeActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_GROUPE_ID = "tn.tp.partaj.GROUPE_ID"
        const val EXTRA_GROUPE_NOM = "tn.tp.partaj.GROUPE_NOM"
    }

    private lateinit var vm: GroupeViewModel
    private var groupeId = 0L
    private var membresCourants: List<Membre> = emptyList()
    private val formatDate = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_groupe)
        findViewById<View>(R.id.racine).appliquerMarges()

        groupeId = intent.getLongExtra(EXTRA_GROUPE_ID, 0L)
        if (groupeId == 0L) {
            finish()
            return
        }
        vm = ViewModelProvider(this, GroupeVMFactory(application, groupeId))[GroupeViewModel::class.java]

        val barre = findViewById<MaterialToolbar>(R.id.toolbar)
        barre.title = intent.getStringExtra(EXTRA_GROUPE_NOM) ?: getString(R.string.app_name)
        barre.setNavigationOnClickListener { finish() }

        preparerAjoutMembre()
        preparerFiltres()

        findViewById<Button>(R.id.btnAjouterDepense).setOnClickListener {
            if (membresCourants.isEmpty()) {
                Snackbar.make(it, R.string.msg_ajouter_membres_d_abord, Snackbar.LENGTH_LONG).show()
            } else {
                startActivity(
                    Intent(this, DepenseActivity::class.java)
                        .putExtra(EXTRA_GROUPE_ID, groupeId)
                )
            }
        }
        findViewById<Button>(R.id.btnRemboursements).setOnClickListener {
            startActivity(
                Intent(this, RemboursementsActivity::class.java)
                    .putExtra(EXTRA_GROUPE_ID, groupeId)
                    .putExtra(EXTRA_GROUPE_NOM, barre.title.toString())
            )
        }

        vm.membres.observe(this) { membres ->
            membresCourants = membres
            afficherMembres(membres)
            configurerFiltreMembre(membres)
        }
        vm.etat.observe(this) { afficherEtat(it) }
    }

    // ----- Membres -----
    private fun preparerAjoutMembre() {
        val saisie = findViewById<TextInputEditText>(R.id.etMembre)
        val champ = findViewById<TextInputLayout>(R.id.tilMembre)
        val bouton = findViewById<Button>(R.id.btnAjouterMembre)
        saisie.doAfterTextChanged { champ.error = null }
        bouton.setOnClickListener {
            vm.ajouterMembre(saisie.text.toString()) { resultat ->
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
                bouton.performClick()
                true
            } else false
        }
    }

    private fun afficherMembres(membres: List<Membre>) {
        val groupe = findViewById<ChipGroup>(R.id.chipsMembres)
        groupe.removeAllViews()
        findViewById<TextView>(R.id.tvAucunMembre).visibility =
            if (membres.isEmpty()) View.VISIBLE else View.GONE
        for (membre in membres) {
            val chip = LayoutInflater.from(this).inflate(R.layout.item_chip_membre, groupe, false) as Chip
            chip.text = membre.nom
            chip.setOnCloseIconClickListener {
                vm.supprimerMembre(membre) { resultat ->
                    if (resultat is Resultat.Erreur) {
                        Snackbar.make(groupe, resultat.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
            groupe.addView(chip)
        }
    }

    // ----- Filtres -----
    private fun preparerFiltres() {
        val categories = listOf(getString(R.string.filtre_toutes_categories)) + Categories.LISTE
        val indexCategorie = categories.indexOf(vm.filtreCategorie.value ?: "").coerceAtLeast(0)
        findViewById<MaterialAutoCompleteTextView>(R.id.spFiltreCategorie)
            .configurer(categories, indexCategorie) { position ->
                vm.choisirFiltreCategorie(if (position == 0) null else categories[position])
            }
    }

    private fun configurerFiltreMembre(membres: List<Membre>) {
        val libelles = listOf(getString(R.string.filtre_tous_membres)) + membres.map { it.nom }
        val index = membres.indexOfFirst { it.id == vm.filtreMembre.value } + 1
        findViewById<MaterialAutoCompleteTextView>(R.id.spFiltreMembre)
            .configurer(libelles, index) { position ->
                vm.choisirFiltreMembre(if (position == 0) null else membres[position - 1].id)
            }
    }

    // ----- Soldes et dépenses -----
    private fun afficherEtat(etat: EtatGroupe) {
        afficherSoldes(etat)
        afficherDepenses(etat)
    }

    private fun afficherSoldes(etat: EtatGroupe) {
        val liste = findViewById<LinearLayout>(R.id.listeSoldes)
        liste.removeAllViews()
        for (ligne in etat.soldes) {
            val vue = LayoutInflater.from(this).inflate(R.layout.item_solde, liste, false)
            vue.findViewById<TextView>(R.id.tvSoldeNom).text = ligne.membre.nom
            val etatTexte = vue.findViewById<TextView>(R.id.tvSoldeEtat)
            val montant = vue.findViewById<TextView>(R.id.tvSoldeMontant)
            when {
                ligne.solde > 0 -> {
                    etatTexte.setText(R.string.solde_a_recevoir)
                    montant.text = "+" + Montant.formater(ligne.solde)
                    montant.setTextColor(ContextCompat.getColor(this, R.color.positif))
                }
                ligne.solde < 0 -> {
                    etatTexte.setText(R.string.solde_a_payer)
                    montant.text = Montant.formater(ligne.solde)
                    montant.setTextColor(ContextCompat.getColor(this, R.color.negatif))
                }
                else -> {
                    etatTexte.setText(R.string.solde_equilibre)
                    montant.text = Montant.formater(0)
                    montant.setTextColor(Color.parseColor("#5F6B76"))
                }
            }
            liste.addView(vue)
        }
        findViewById<TextView>(R.id.tvTotal).text =
            getString(R.string.total_groupe, Montant.formater(etat.totalGroupe))
    }

    private fun afficherDepenses(etat: EtatGroupe) {
        val liste = findViewById<LinearLayout>(R.id.listeDepenses)
        liste.removeAllViews()
        val vide = findViewById<TextView>(R.id.tvAucuneDepense)
        vide.visibility = if (etat.depenses.isEmpty()) View.VISIBLE else View.GONE
        vide.setText(
            if (etat.nbDepensesTotal == 0) R.string.aucune_depense else R.string.aucune_depense_filtre
        )
        for (ligne in etat.depenses) {
            val d = ligne.depense
            val vue = LayoutInflater.from(this).inflate(R.layout.item_depense, liste, false)
            vue.findViewById<TextView>(R.id.tvDepTitre).text = d.description
            vue.findViewById<TextView>(R.id.tvDepDetail).text = getString(
                R.string.depense_detail, ligne.payeurNom, d.categorie,
                ligne.nbParticipants, formatDate.format(Date(d.dateMillis))
            )
            vue.findViewById<TextView>(R.id.tvDepMontant).text = Montant.formater(d.montantMillimes)
            vue.setOnClickListener {
                startActivity(
                    Intent(this, DepenseActivity::class.java)
                        .putExtra(EXTRA_GROUPE_ID, groupeId)
                        .putExtra(DepenseActivity.EXTRA_DEPENSE_ID, d.id)
                )
            }
            liste.addView(vue)
        }
        findViewById<TextView>(R.id.tvTotalAffiche).text =
            getString(R.string.total_affiche, etat.depenses.size, Montant.formater(etat.totalAffiche))
    }
}
