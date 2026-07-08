package com.colinho.tangible.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import android.content.Context
import kotlinx.coroutines.flow.Flow

enum class Category(val label: String) {
    CASH("Cash & Savings"),
    CPF("CPF"),
    INVESTMENT("Investments"),
    INSURANCE("Insurance"),
    PROPERTY("Properties")
}

/**
 * Single flexible record used by every category.
 * Only the fields relevant to a category are populated; the rest stay null/0.
 *
 * Net worth contribution:
 *   PROPERTY   -> value - mortgage
 *   INSURANCE  -> cashValue   (sumAssured is protection only, never summed)
 *   others     -> value
 */
@Entity(tableName = "records")
data class Record(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: Category,
    val name: String,
    val value: Double = 0.0,          // current value (SGD)
    val subType: String = "",         // e.g. "Stock / ETF", "SSB", "Savings", "Endowment"
    val note: String = "",
    val accountNo: String = "",
    val holder: String = "",

    // investment extras
    val shares: Double? = null,
    val investedCost: Double? = null,

    // insurance extras
    val cashValue: Double? = null,
    val sumAssured: Double? = null,
    val premium: String = "",

    // property extras
    val mortgage: Double? = null,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /** Amount this record adds to total net worth. */
    fun netContribution(): Double = when (category) {
        Category.PROPERTY -> value - (mortgage ?: 0.0)
        Category.INSURANCE -> cashValue ?: 0.0
        else -> value
    }
}

@Dao
interface RecordDao {
    @Query("SELECT * FROM records ORDER BY category, name")
    fun all(): Flow<List<Record>>

    @Query("SELECT * FROM records WHERE category = :category ORDER BY name")
    fun byCategory(category: Category): Flow<List<Record>>

    @Insert
    suspend fun insert(record: Record): Long

    @Update
    suspend fun update(record: Record)

    @Delete
    suspend fun delete(record: Record)
}

class Converters {
    @TypeConverter fun fromCategory(c: Category): String = c.name
    @TypeConverter fun toCategory(s: String): Category = Category.valueOf(s)
}

@Database(entities = [Record::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tangible.db"
                ).build().also { INSTANCE = it }
            }
    }
}
