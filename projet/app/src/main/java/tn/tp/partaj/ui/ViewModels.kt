package tn.tp.partaj.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import tn.tp.partaj.data.Depense
import tn.tp.partaj.data.Groupe
import tn.tp.partaj.data.Membre
import tn.tp.partaj.data.PartajRepository
import tn.tp.partaj.data.Reglement
import tn.tp.partaj.data.Resultat
import tn.tp.partaj.metier.CalculSoldes
import tn.tp.partaj.metier.Categories
import tn.tp.partaj.metier.ControleDepense
import tn.tp.partaj.metier.DepenseCalc
import tn.tp.partaj.metier.ReglementCalc
import tn.tp.partaj.metier.Virement

// ---------- Lignes prêtes à afficher ----------
class LigneSolde(val membre: Membre, val solde: Long)
class LigneDepense(val depense: Depense, val payeurNom: String, val nbParticipants: Int)
class LigneVirement(val virement: Virement, val deNom: String, val versNom: String)
class LigneReglement(val reglement: Reglement, val deNom: String, val versNom: String)

/** Tout ce que les écrans « groupe » et « remboursements » ont besoin d'afficher. */
class EtatGroupe(
    val soldes: List<LigneSolde>,
    val depenses: List<LigneDepense>,
    val totalGroupe: Long,
    val totalAffiche: Long,
    val virements: List<LigneVirement>,
    val reglements: List<LigneReglement>,
    val nbDepensesTotal: Int
)

// ---------- Écran d'accueil : liste des groupes ----------
class GroupesViewModel(application: Application) : AndroidViewModel(application) {
    private val depot = PartajRepository(application)
    val groupes: LiveData<List<Groupe>> = depot.groupes

    fun creerGroupe(nom: String, fin: (Resultat) -> Unit) {
        viewModelScope.launch { fin(depot.creerGroupe(nom)) }
    }

    fun supprimerGroupe(groupe: Groupe) {
        viewModelScope.launch { depot.supprimerGroupe(groupe) }
    }
}

// ---------- Écrans « groupe » et « remboursements » ----------
class GroupeViewModel(application: Application, val groupeId: Long) : AndroidViewModel(application) {
    private val depot = PartajRepository(application)

    val membres: LiveData<List<Membre>> = depot.membres(groupeId)
    private val depenses = depot.depenses(groupeId)
    private val participants = depot.participants(groupeId)
    private val reglements = depot.reglements(groupeId)

    /** Filtres choisis : conservés pendant la rotation car le ViewModel survit. null = « tous ». */
    val filtreMembre = MutableLiveData<Long?>(null)
    val filtreCategorie = MutableLiveData<String?>(null)

    val etat = MediatorLiveData<EtatGroupe>()

    init {
        // Chaque changement d'une source (données ou filtres) recalcule l'état affiché
        etat.addSource(membres) { recalculer() }
        etat.addSource(depenses) { recalculer() }
        etat.addSource(participants) { recalculer() }
        etat.addSource(reglements) { recalculer() }
        etat.addSource(filtreMembre) { recalculer() }
        etat.addSource(filtreCategorie) { recalculer() }
    }

    private fun recalculer() {
        val listeMembres = membres.value ?: return
        val listeDepenses = depenses.value ?: return
        val listeLiens = participants.value ?: return
        val listeReglements = reglements.value ?: return

        val noms = listeMembres.associate { it.id to it.nom }
        val parDepense = listeLiens.groupBy({ it.depenseId }, { it.membreId })

        // Une dépense sans participant (état transitoire pendant une mise à jour) est ignorée.
        val calculables = listeDepenses
            .map { DepenseCalc(it.payeurId, it.montantMillimes, parDepense[it.id].orEmpty()) }
            .filter { it.participants.isNotEmpty() }
        val soldes = CalculSoldes.soldes(
            listeMembres.map { it.id },
            calculables,
            listeReglements.map { ReglementCalc(it.deMembreId, it.versMembreId, it.montantMillimes) }
        )

        val membreFiltre = filtreMembre.value
        val categorieFiltre = filtreCategorie.value
        val affichees = listeDepenses.filter { d ->
            (categorieFiltre == null || d.categorie == categorieFiltre) &&
                (membreFiltre == null || d.payeurId == membreFiltre ||
                    membreFiltre in parDepense[d.id].orEmpty())
        }

        etat.value = EtatGroupe(
            soldes = listeMembres.map { LigneSolde(it, soldes[it.id] ?: 0L) },
            depenses = affichees.map {
                LigneDepense(it, noms[it.payeurId] ?: "?", parDepense[it.id].orEmpty().size)
            },
            totalGroupe = listeDepenses.sumOf { it.montantMillimes },
            totalAffiche = affichees.sumOf { it.montantMillimes },
            virements = CalculSoldes.remboursements(soldes).map {
                LigneVirement(it, noms[it.deId] ?: "?", noms[it.versId] ?: "?")
            },
            reglements = listeReglements.map {
                LigneReglement(it, noms[it.deMembreId] ?: "?", noms[it.versMembreId] ?: "?")
            },
            nbDepensesTotal = listeDepenses.size
        )
    }

    fun choisirFiltreMembre(id: Long?) {
        if (filtreMembre.value != id) filtreMembre.value = id
    }

    fun choisirFiltreCategorie(categorie: String?) {
        if (filtreCategorie.value != categorie) filtreCategorie.value = categorie
    }

    fun ajouterMembre(nom: String, fin: (Resultat) -> Unit) {
        viewModelScope.launch { fin(depot.ajouterMembre(groupeId, nom)) }
    }

    fun supprimerMembre(membre: Membre, fin: (Resultat) -> Unit) {
        viewModelScope.launch { fin(depot.supprimerMembre(membre)) }
    }

    fun marquerRegle(virement: Virement) {
        viewModelScope.launch { depot.marquerRegle(groupeId, virement) }
    }
}

class GroupeVMFactory(private val application: Application, private val groupeId: Long) :
    ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        GroupeViewModel(application, groupeId) as T
}

// ---------- Écran « dépense » (ajout / modification) ----------
class DepenseViewModel(
    application: Application,
    private val groupeId: Long,
    private val depenseId: Long
) : AndroidViewModel(application) {
    private val depot = PartajRepository(application)

    val membres: LiveData<List<Membre>> = depot.membres(groupeId)
    val modeModification = depenseId != 0L

    // État du formulaire gardé pendant la rotation
    var payeurId: Long? = null
    var categorie: String = Categories.LISTE.first()
    val participantsChoisis = mutableSetOf<Long>()
    var textesInitialises = false
    val depenseInitiale = MutableLiveData<Depense?>()

    init {
        if (modeModification) {
            viewModelScope.launch {
                val depense = depot.depense(depenseId)
                if (depense != null) {
                    payeurId = depense.payeurId
                    categorie = depense.categorie
                    participantsChoisis.addAll(depot.participantsDe(depenseId))
                    depenseInitiale.value = depense
                }
            }
        }
    }

    fun enregistrer(description: String, montantTexte: String, fin: (ControleDepense) -> Unit) {
        viewModelScope.launch {
            fin(
                depot.enregistrerDepense(
                    depenseId, groupeId, description, montantTexte,
                    payeurId, categorie, participantsChoisis.toSet()
                )
            )
        }
    }

    fun supprimer(fin: () -> Unit) {
        viewModelScope.launch {
            depot.supprimerDepense(depenseId)
            fin()
        }
    }
}

class DepenseVMFactory(
    private val application: Application,
    private val groupeId: Long,
    private val depenseId: Long
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        DepenseViewModel(application, groupeId, depenseId) as T
}
