package tn.tp.partaj.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.LiveData
import tn.tp.partaj.R
import tn.tp.partaj.metier.ControleDepense
import tn.tp.partaj.metier.Virement

/** Résultat d'une opération : réussie, ou refusée avec le message à afficher. */
sealed class Resultat {
    object Ok : Resultat()
    data class Erreur(@StringRes val message: Int) : Resultat()
}

/**
 * Point d'accès unique aux données : applique les validations puis appelle les DAO.
 */
class PartajRepository(contexte: Context) {

    private val base = PartajDatabase.obtenir(contexte)
    private val groupeDao = base.groupeDao()
    private val membreDao = base.membreDao()
    private val depenseDao = base.depenseDao()
    private val reglementDao = base.reglementDao()

    // ----- Groupes -----
    val groupes: LiveData<List<Groupe>> = groupeDao.tous()

    suspend fun creerGroupe(nomSaisi: String): Resultat {
        val nom = nomSaisi.trim()
        if (nom.isEmpty()) return Resultat.Erreur(R.string.err_groupe_vide)
        if (groupeDao.compterNom(nom) > 0) return Resultat.Erreur(R.string.err_groupe_doublon)
        groupeDao.inserer(Groupe(nom = nom))
        return Resultat.Ok
    }

    suspend fun supprimerGroupe(groupe: Groupe) = groupeDao.supprimer(groupe)

    // ----- Membres -----
    fun membres(groupeId: Long) = membreDao.duGroupe(groupeId)

    suspend fun ajouterMembre(groupeId: Long, nomSaisi: String): Resultat {
        val nom = nomSaisi.trim()
        if (nom.isEmpty()) return Resultat.Erreur(R.string.err_membre_vide)
        if (membreDao.compterNom(groupeId, nom) > 0) return Resultat.Erreur(R.string.err_membre_doublon)
        membreDao.inserer(Membre(groupeId = groupeId, nom = nom))
        return Resultat.Ok
    }

    /** Un membre déjà utilisé dans une dépense ou un remboursement ne peut pas être supprimé. */
    suspend fun supprimerMembre(membre: Membre): Resultat {
        if (membreDao.compterUsages(membre.id) > 0) return Resultat.Erreur(R.string.err_membre_utilise)
        membreDao.supprimer(membre.id)
        return Resultat.Ok
    }

    // ----- Dépenses -----
    fun depenses(groupeId: Long) = depenseDao.duGroupe(groupeId)
    fun participants(groupeId: Long) = depenseDao.participantsDuGroupe(groupeId)

    suspend fun depense(id: Long): Depense? = depenseDao.parId(id)
    suspend fun participantsDe(depenseId: Long): List<Long> = depenseDao.participantsDe(depenseId)

    /**
     * Crée (depenseId == 0) ou modifie une dépense après contrôle des règles.
     * Renvoie le résultat du contrôle : Valide si l'enregistrement a eu lieu.
     */
    suspend fun enregistrerDepense(
        depenseId: Long,
        groupeId: Long,
        description: String,
        montantTexte: String,
        payeurId: Long?,
        categorie: String,
        participants: Set<Long>
    ): ControleDepense {
        val controle = ControleDepense.verifier(montantTexte, payeurId, participants)
        if (controle !is ControleDepense.Valide || payeurId == null) return controle
        val libelle = description.trim().ifEmpty { categorie }
        if (depenseId == 0L) {
            val nouvelle = Depense(
                groupeId = groupeId, description = libelle, montantMillimes = controle.montant,
                payeurId = payeurId, categorie = categorie, dateMillis = System.currentTimeMillis()
            )
            depenseDao.creer(nouvelle, participants.toList())
        } else {
            val ancienne = depenseDao.parId(depenseId) ?: return controle
            val modifiee = ancienne.copy(
                description = libelle, montantMillimes = controle.montant,
                payeurId = payeurId, categorie = categorie
            )
            depenseDao.modifier(modifiee, participants.toList())
        }
        return controle
    }

    suspend fun supprimerDepense(id: Long) = depenseDao.supprimer(id)

    // ----- Remboursements -----
    fun reglements(groupeId: Long) = reglementDao.duGroupe(groupeId)

    /** Marque un remboursement proposé comme réglé : il est enregistré et modifie les soldes. */
    suspend fun marquerRegle(groupeId: Long, virement: Virement) {
        reglementDao.inserer(
            Reglement(
                groupeId = groupeId, deMembreId = virement.deId, versMembreId = virement.versId,
                montantMillimes = virement.montant, dateMillis = System.currentTimeMillis()
            )
        )
    }
}
