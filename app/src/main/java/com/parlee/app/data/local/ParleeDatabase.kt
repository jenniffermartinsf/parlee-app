package com.parlee.app.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ResidentEntity::class, ChoreEntity::class, HistoryEntity::class, WeekEntity::class],
    version = 2,
    exportSchema = true,
    // v2: tabela "weeks" do Acordo da Semana (só adiciona tabela, dados antigos ficam).
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class ParleeDatabase : RoomDatabase() {
    abstract fun residentDao(): ResidentDao
    abstract fun choreDao(): ChoreDao
    abstract fun historyDao(): HistoryDao
    abstract fun weekDao(): WeekDao

    companion object {
        fun create(context: Context): ParleeDatabase =
            Room.databaseBuilder(context, ParleeDatabase::class.java, "parlee.db").build()
    }
}
