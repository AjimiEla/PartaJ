package tn.tp.partaj.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Un groupe de personnes qui partagent des dépenses (colocation, voyage...). */
@Entity(tableName = "groupe")
data class Groupe(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nom: String
)

/** Un membre appartient à un seul groupe ; supprimer le groupe supprime ses membres. */
@Entity(
    tableName = "membre",
    foreignKeys = [ForeignKey(
        entity = Groupe::class, parentColumns = ["id"],
        childColumns = ["groupeId"], onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("groupeId")]
)
data class Membre(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupeId: Long,
    val nom: String
)

/** Une dépense : [montantMillimes] payé par [payeurId] pour le compte des participants. */
@Entity(
    tableName = "depense",
    foreignKeys = [
        ForeignKey(
            entity = Groupe::class, parentColumns = ["id"],
            childColumns = ["groupeId"], onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Membre::class, parentColumns = ["id"],
            childColumns = ["payeurId"], onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupeId"), Index("payeurId")]
)
data class Depense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupeId: Long,
    val description: String,
    val montantMillimes: Long,
    val payeurId: Long,
    val categorie: String,
    val dateMillis: Long
)

/** Lien « membre concerné par la dépense » (relation plusieurs-à-plusieurs). */
@Entity(
    tableName = "depense_participant",
    primaryKeys = ["depenseId", "membreId"],
    foreignKeys = [
        ForeignKey(
            entity = Depense::class, parentColumns = ["id"],
            childColumns = ["depenseId"], onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Membre::class, parentColumns = ["id"],
            childColumns = ["membreId"], onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("membreId")]
)
data class DepenseParticipant(
    val depenseId: Long,
    val membreId: Long
)

/** Un remboursement réellement effectué entre deux membres (« marqué comme réglé »). */
@Entity(
    tableName = "reglement",
    foreignKeys = [
        ForeignKey(
            entity = Groupe::class, parentColumns = ["id"],
            childColumns = ["groupeId"], onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Membre::class, parentColumns = ["id"],
            childColumns = ["deMembreId"], onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Membre::class, parentColumns = ["id"],
            childColumns = ["versMembreId"], onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupeId"), Index("deMembreId"), Index("versMembreId")]
)
data class Reglement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupeId: Long,
    val deMembreId: Long,
    val versMembreId: Long,
    val montantMillimes: Long,
    val dateMillis: Long
)
