package tn.tp.partaj.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Base SQLite locale (Room) : les données restent sur le téléphone, hors ligne. */
@Database(
    entities = [Groupe::class, Membre::class, Depense::class, DepenseParticipant::class, Reglement::class],
    version = 1,
    exportSchema = false
)
abstract class PartajDatabase : RoomDatabase() {
    abstract fun groupeDao(): GroupeDao
    abstract fun membreDao(): MembreDao
    abstract fun depenseDao(): DepenseDao
    abstract fun reglementDao(): ReglementDao

    companion object {
        @Volatile
        private var instance: PartajDatabase? = null

        fun obtenir(contexte: Context): PartajDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    contexte.applicationContext, PartajDatabase::class.java, "partaj.db"
                ).build().also { instance = it }
            }
    }
}
