package com.spikecheck.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** One logged food. [epochDay] is the local date, so "today" and "this week" are simple range queries. */
@Entity(tableName = "food_log")
data class FoodLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val epochDay: Long,
    val name: String,
    val portion: String,
    val calories: Int,
    val caloriesLow: Int,
    val caloriesHigh: Int,
    val impact: Impact,
    val quality: Quality,
    val source: Source,
    val isTreat: Boolean,
)

/** Thumbs up/down on a verdict: the diagnostic for whether the blood-sugar verdicts are any good. */
@Entity(tableName = "verdict_feedback")
data class VerdictFeedback(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val name: String,
    val source: Source,
    val impact: Impact,
    val agree: Boolean,
)

@Dao
interface FoodLogDao {
    @Insert
    suspend fun insert(log: FoodLog): Long

    @Query("DELETE FROM food_log WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM food_log WHERE epochDay = :day ORDER BY timestamp DESC")
    fun forDay(day: Long): Flow<List<FoodLog>>

    @Query("SELECT * FROM food_log WHERE epochDay BETWEEN :from AND :to ORDER BY timestamp DESC")
    fun between(from: Long, to: Long): Flow<List<FoodLog>>

    @Query("SELECT * FROM food_log WHERE isTreat = 1 ORDER BY timestamp DESC")
    suspend fun treats(): List<FoodLog>

    @Insert
    suspend fun insertFeedback(feedback: VerdictFeedback)
}

@Database(entities = [FoodLog::class, VerdictFeedback::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodLogDao(): FoodLogDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "spikecheck.db").build()
    }
}
