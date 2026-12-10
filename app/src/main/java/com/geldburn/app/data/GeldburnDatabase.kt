package com.geldburn.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@androidx.room.Entity
 data class PreferenceRecord(@androidx.room.PrimaryKey val id: Int = 1, val json: String)

@Dao
interface LedgerDao {
    @Query("SELECT * FROM PreferenceRecord WHERE id = 1")
    fun preferences(): Flow<PreferenceRecord?>
    @Query("SELECT * FROM PreferenceRecord WHERE id = 1")
    suspend fun preferencesNow(): PreferenceRecord?
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun putPreferences(record: PreferenceRecord)

    @Query("DELETE FROM LedgerEntry")
    suspend fun clearEntries()
    @Query("DELETE FROM SavingsAccount")
    suspend fun clearSavings()
    @Query("DELETE FROM PeriodRecord")
    suspend fun clearPeriods()
    @Query("SELECT * FROM SavingsAccount ORDER BY rowid")
    suspend fun accountsNow(): List<SavingsAccount>

    @Query("SELECT * FROM LedgerEntry")
    fun observe(): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM PeriodRecord ORDER BY start")
    fun periods(): Flow<List<PeriodRecord>>

    @Query("SELECT * FROM PeriodRecord ORDER BY start")
    suspend fun periodsNow(): List<PeriodRecord>

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun putPeriod(record: PeriodRecord)

    @Query("SELECT * FROM SavingsAccount ORDER BY rowid")
    fun savings(): Flow<List<SavingsAccount>>

    @Query("SELECT * FROM LedgerEntry")
    suspend fun entriesNow(): List<LedgerEntry>

    @Query("SELECT * FROM SavingsAccount WHERE id = :id")
    suspend fun account(id: String): SavingsAccount?

    @Insert
    suspend fun insertAccount(account: SavingsAccount)

    @Update
    suspend fun updateAccount(account: SavingsAccount): Int

    @Insert
    suspend fun insert(entry: LedgerEntry)

    @Update
    suspend fun update(entry: LedgerEntry): Int

    @Delete
    suspend fun delete(entry: LedgerEntry): Int
}

@Database(entities = [LedgerEntry::class, SavingsAccount::class, PeriodRecord::class, PreferenceRecord::class], version = 3, exportSchema = true)
abstract class GeldburnDatabase : RoomDatabase() {
    abstract fun ledger(): LedgerDao

    companion object {
        @Volatile private var instance: GeldburnDatabase? = null

        fun get(context: Context): GeldburnDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, GeldburnDatabase::class.java, "geldburn.db"
            ).addMigrations(object : androidx.room.migration.Migration(1, 2) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE LedgerEntry ADD COLUMN savingsId TEXT DEFAULT NULL")
                    db.execSQL("ALTER TABLE SavingsAccount ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
                }
            }, object : androidx.room.migration.Migration(2, 3) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `PreferenceRecord` (`id` INTEGER NOT NULL, `json` TEXT NOT NULL, PRIMARY KEY(`id`))")
                }
            }).build().also { instance = it }
        }
    }
}
