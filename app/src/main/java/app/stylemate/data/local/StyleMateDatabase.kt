package app.stylemate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ClothingItemEntity::class,
        OutfitEntity::class,
        OutfitItemEntity::class,
        UserEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class StyleMateDatabase : RoomDatabase() {

    abstract fun clothingDao(): ClothingDao
    abstract fun outfitDao(): OutfitDao
    abstract fun linkDao(): LinkDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var instance: StyleMateDatabase? = null

        fun get(context: Context): StyleMateDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                StyleMateDatabase::class.java,
                "stylemate.db"
            )
                // Миграции вместо стирания: данные гардероба переживают обновление.
                // fallbackToDestructiveMigration здесь намеренно НЕ используется —
                // он бы молча удалял вещи и образы пользователя.
                .addMigrations(*Migrations.ALL)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                })
                .build()
                .also { instance = it }
        }
    }
}
