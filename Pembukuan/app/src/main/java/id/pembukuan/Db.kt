package id.pembukuan

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trx")
data class Trx(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,            // epoch day
    val isIncome: Boolean,
    val amount: Long,
    val category: String,
    val note: String
)

@Dao
interface TrxDao {
    @Query("SELECT * FROM trx ORDER BY date DESC, id DESC")
    fun all(): Flow<List<Trx>>

    @Insert
    suspend fun insert(t: Trx)

    @Delete
    suspend fun delete(t: Trx)
}

@Database(entities = [Trx::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): TrxDao

    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "buku.db")
                .build().also { inst = it }
        }
    }
}
