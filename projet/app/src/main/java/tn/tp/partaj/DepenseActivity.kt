package tn.tp.partaj

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import tn.tp.partaj.data.Membre
import tn.tp.partaj.metier.CalculSoldes
import tn.tp.partaj.metier.Categories
import tn.tp.partaj.metier.ControleDepense
import tn.tp.partaj.metier.Montant
import tn.tp.partaj.ui.DepenseVMFactory
import tn.tp.partaj.ui.DepenseViewModel
import tn.tp.partaj.ui.appliquerMarges
import tn.tp.partaj.ui.configurer

/**
 * Formulaire d'une dépense : création, ou modification si EXTRA_DEPENSE_ID est transmis.
 */
class DepenseActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_DEPENSE_ID = "tn.tp.partaj.DEPENSE_ID"
    }

    private lateinit var vm: DepenseViewModel
    private lateinit var etDescription: TextInputEditText
    private lateinit var etMontant: TextInputEditText
    private lateinit var tilMontant: TextInputLayout
    private lateinit var tilPayeur: TextInputLayout
    private lateinit var tvErreurParticipants: TextView
    private lateinit var tvApercu: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_depense)
        findViewById<View>(R.id.racine).appliquerMarges()

        val groupeId = intent.getLongExtra(GroupeActivity.EXTRA_GROUPE_ID, 0L)
        val depenseId = intent.getLongExtra(EXTRA_DEPENSE_ID, 0L)
        if (groupeId == 0L) {
            finish()
            return
        }
        vm = ViewModelProvider(this, DepenseVMFactory(application, groupeId, depenseId))[DepenseViewModel::class.java]

        val barre = findViewById<MaterialToolbar>(R.id.toolbar)
        barre.setTitle(if (vm.modeModification) R.string.titre_modifier_depense else R.string.titre_nouvelle_depense)
        barre.setNavigationOnClickListener { finish() }

        etDescription = findViewById(R.id.etDescription)
        etMontant = findViewById(R.id.etMontant)
        tilMontant = findViewById(R.id.tilMontant)
        tilPayeur = findViewById(R.id.tilPayeur)
        tvErreurParticipants = findViewById(R.id.tvErreurParticipants)
        tvApercu = findViewById(R.id.tvApercu)

        etMontant.doAfterTextChanged {
            tilMontant.error = null
            majApercu()
        }

        findViewById<MaterialAutoCompleteTextView>(R.id.spCategorie).configurer(
            Categories.LISTE, Categories.LISTE.indexOf(vm.categorie).coerceAtLeast(0)
        ) { position -> vm.categorie = Categories.LISTE[position] }

        findViewById<Button>(R.id.btnEnregistrer).setOnClickListener { enregistrer() }
        val btnSupprimer = findViewById<Button>(R.id.btnSupprimerDepense)
        btnSupprimer.visibility = if (vm.modeModification) View.VISIBLE else View.GONE
        btnSupprimer.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialogue_supprimer_depense_titre)
                .setMessage(R.string.dialogue_supprimer_depense_message)
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.supprimer) { _, _ -> vm.supprimer { finish() } }
                .show()
        }

        // Mode modification : on remplit les champs texte une seule fois (pas après une rotation)
        vm.depenseInitiale.observe(this) { depense ->
            if (depense != null && !vm.textesInitialises) {
                etDescription.setText(depense.description)
                etMontant.setText(Montant.versSaisie(depense.montantMillimes))
                vm.textesInitialises = true
            }
            construireListes()
        }
        vm.membres.observe(this) { construireListes() }
    }

    /** (Re)construit la liste des payeurs et les cases « participants » à partir de l'état du ViewModel. */
    private fun construireListes() {
        val membres: List<Membre> = vm.membres.value ?: return

        val menuPayeur = findViewById<MaterialAutoCompleteTextView>(R.id.spPayeur)
        menuPayeur.configurer(
            membres.map { it.nom }, membres.indexOfFirst { it.id == vm.payeurId }
        ) { position ->
            vm.payeurId = membres[position].id
            tilPayeur.error = null
        }

        val conteneur = findViewById<LinearLayout>(R.id.llParticipants)
        conteneur.removeAllViews()
        for (membre in membres) {
            val caseMembre = MaterialCheckBox(this)
            caseMembre.text = membre.nom
            caseMembre.minHeight = (48 * resources.displayMetrics.density).toInt()
            caseMembre.isChecked = membre.id in vm.participantsChoisis
            caseMembre.setOnCheckedChangeListener { _, coche ->
                if (coche) vm.participantsChoisis.add(membre.id) else vm.participantsChoisis.remove(membre.id)
                tvErreurParticipants.visibility = View.GONE
                majApercu()
            }
            conteneur.addView(caseMembre)
        }
        majApercu()
    }

    /** Montre à l'avance la part de chaque participant (règle de répartition en millimes). */
    private fun majApercu() {
        val montant = Montant.analyser(etMontant.text.toString())
        if (montant == null || montant <= 0 || vm.participantsChoisis.isEmpty()) {
            tvApercu.setText(R.string.apercu_vide)
            return
        }
        val parts = CalculSoldes.repartir(montant, vm.participantsChoisis.toList()).values
        val minimum = parts.min()
        val maximum = parts.max()
        tvApercu.text = if (minimum == maximum) {
            getString(R.string.apercu_egal, Montant.formater(minimum), parts.size)
        } else {
            getString(R.string.apercu_inegal, Montant.formater(minimum), Montant.formater(maximum), parts.size)
        }
    }

    private fun enregistrer() {
        vm.enregistrer(etDescription.text.toString(), etMontant.text.toString()) { controle ->
            when (controle) {
                is ControleDepense.Valide -> finish()
                is ControleDepense.Refuse -> when (controle.erreur) {
                    ControleDepense.Erreur.MONTANT_INVALIDE ->
                        tilMontant.error = getString(R.string.err_montant_invalide)
                    ControleDepense.Erreur.MONTANT_NON_POSITIF ->
                        tilMontant.error = getString(R.string.err_montant_positif)
                    ControleDepense.Erreur.PAYEUR_ABSENT ->
                        tilPayeur.error = getString(R.string.err_payeur_absent)
                    ControleDepense.Erreur.AUCUN_PARTICIPANT ->
                        tvErreurParticipants.visibility = View.VISIBLE
                }
            }
        }
    }
}
