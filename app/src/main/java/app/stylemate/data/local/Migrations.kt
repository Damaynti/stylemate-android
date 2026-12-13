package app.stylemate.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Миграции схемы базы.
 *
 * Зачем: при обновлении приложения (в том числе при установке новой версии
 * из Android Studio поверх старой) база остаётся на диске. Если схема
 * изменилась, а миграции нет, Room либо падает, либо (с
 * `fallbackToDestructiveMigration`) стирает все данные пользователя.
 * Поэтому каждая версия схемы получает свой объект [Migration], и данные
 * гардероба и образов переживают обновление.
 */
object Migrations {

    /**
     * 1 → 2: появился тип вещи `kind` для правил подбора образа.
     * Колонка nullable, поэтому достаточно ADD COLUMN — строки не теряются.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `clothing_items` ADD COLUMN `kind` TEXT")
        }
    }

    /**
     * 2 → 3: появилась локальная регистрация — таблица пользователей.
     * Уникальный индекс на `login` не даёт сохранить два одинаковых логина,
     * даже если проверка в коде будет обойдена.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `users` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`login` TEXT NOT NULL, " +
                    "`passwordHash` TEXT NOT NULL, " +
                    "`salt` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL)"
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_login` ON `users` (`login`)")
        }
    }

    /**
     * 3 → 4: ручной тип вещи убран из приложения — пользователь выбирает только категорию,
     * а тип для сборки комплекта вычисляется автоматически ([app.stylemate.domain.ItemKind.detect]).
     * Колонку `kind` удаляем: SQLite умеет DROP COLUMN с версии 3.35 (Android 12+),
     * поэтому для старых версий таблица пересоздаётся с копированием данных —
     * вещи, образы и связи при этом не теряются.
     */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `clothing_items` DROP COLUMN `kind`")
        }
    }

    /**
     * 4 → 5: вещи и образы теперь принадлежат аккаунту — появилась колонка `userId`.
     *
     * У старых записей владельца нет (`userId = 0`), поэтому после миграции
     * репозиторий привязывает их к первому аккаунту — иначе гардероб,
     * который уже был на устройстве, пропал бы из глаз.
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `clothing_items` ADD COLUMN `userId` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_clothing_items_userId` ON `clothing_items` (`userId`)")
            db.execSQL("ALTER TABLE `outfits` ADD COLUMN `userId` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_outfits_userId` ON `outfits` (`userId`)")
        }
    }

    /** Все миграции по порядку — передаются в Room при создании базы. */
    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
}
