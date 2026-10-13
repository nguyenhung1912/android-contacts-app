package com.contactsapp.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.contactsapp.data.local.dao.ContactDao
import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity

@Database(
    entities = [ContactEntity::class, PhoneNumberEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun contactDao(): ContactDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contacts ADD COLUMN systemContactId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE contacts ADD COLUMN systemRawContactId INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE contacts ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'SYNCED'")
                db.execSQL("ALTER TABLE contacts ADD COLUMN lastModified INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_contacts_systemContactId ON contacts (systemContactId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_contacts_systemRawContactId ON contacts (systemRawContactId)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "contacts_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
