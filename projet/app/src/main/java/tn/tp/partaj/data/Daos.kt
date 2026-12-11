package tn.tp.partaj.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface GroupeDao {
    @Insert
    suspend fun inserer(groupe: Groupe): Long

    @Query("SELECT * FROM groupe ORDER BY nom COLLATE NOCASE")
    fun tous(): LiveData<List<Groupe>>

    @Query("SELECT COUNT(*) FROM groupe WHERE nom = :nom COLLATE NOCASE")
    suspend fun compterNom(nom: String): Int

    @Query("SELECT * FROM groupe WHERE id = :id")
    suspend fun parId(id: Long): Groupe?

    @Delete
    suspend fun supprimer(groupe: Groupe)
}

@Dao
interface MembreDao {
    @Insert
    suspend fun inserer(membre: Membre): Long

    @Query("SELECT * FROM membre WHERE groupeId = :groupeId ORDER BY id")
    fun duGroupe(groupeId: Long): LiveData<List<Membre>>

    @Query("SELECT COUNT(*) FROM membre WHERE groupeId = :groupeId AND nom = :nom COLLATE NOCASE")
    suspend fun compterNom(groupeId: Long, nom: String): Int

    /** Nombre de dépenses et de remboursements où ce membre apparaît. */
    @Query(
        "SELECT (SELECT COUNT(*) FROM depense WHERE payeurId = :id) + " +
            "(SELECT COUNT(*) FROM depense_participant WHERE membreId = :id) + " +
            "(SELECT COUNT(*) FROM reglement WHERE deMembreId = :id OR versMembreId = :id)"
    )
    suspend fun compterUsages(id: Long): Int

    @Query("DELETE FROM membre WHERE id = :id")
    suspend fun supprimer(id: Long)
}

@Dao
abstract class DepenseDao {
    @Insert
    abstract suspend fun insererDepense(depense: Depense): Long

    @Update
    abstract suspend fun mettreAJourDepense(depense: Depense)

    @Insert
    abstract suspend fun insererParticipants(liens: List<DepenseParticipant>)

    @Query("DELETE FROM depense_participant WHERE depenseId = :depenseId")
    abstract suspend fun viderParticipants(depenseId: Long)

    @Query("DELETE FROM depense WHERE id = :id")
    abstract suspend fun supprimer(id: Long)

    @Query("SELECT * FROM depense WHERE groupeId = :groupeId ORDER BY dateMillis DESC, id DESC")
    abstract fun duGroupe(groupeId: Long): LiveData<List<Depense>>

    @Query(
        "SELECT p.* FROM depense_participant p " +
            "INNER JOIN depense d ON d.id = p.depenseId WHERE d.groupeId = :groupeId"
    )
    abstract fun participantsDuGroupe(groupeId: Long): LiveData<List<DepenseParticipant>>

    @Query("SELECT * FROM depense WHERE id = :id")
    abstract suspend fun parId(id: Long): Depense?

    @Query("SELECT membreId FROM depense_participant WHERE depenseId = :depenseId ORDER BY membreId")
    abstract suspend fun participantsDe(depenseId: Long): List<Long>

    /** Crée la dépense et ses participants en une seule transaction (tout ou rien). */
    @Transaction
    open suspend fun creer(depense: Depense, participants: List<Long>): Long {
        val id = insererDepense(depense)
        insererParticipants(participants.map { DepenseParticipant(id, it) })
        return id
    }

    /** Modifie la dépense et remplace ses participants en une seule transaction. */
    @Transaction
    open suspend fun modifier(depense: Depense, participants: List<Long>) {
        mettreAJourDepense(depense)
        viderParticipants(depense.id)
        insererParticipants(participants.map { DepenseParticipant(depense.id, it) })
    }
}

@Dao
interface ReglementDao {
    @Insert
    suspend fun inserer(reglement: Reglement): Long

    @Query("SELECT * FROM reglement WHERE groupeId = :groupeId ORDER BY id DESC")
    fun duGroupe(groupeId: Long): LiveData<List<Reglement>>
}
