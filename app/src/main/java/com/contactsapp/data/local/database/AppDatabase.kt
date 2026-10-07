package com.contactsapp.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.contactsapp.data.local.dao.ContactDao
import com.contactsapp.data.local.entity.ContactEntity
import com.contactsapp.data.local.entity.PhoneNumberEntity

@Database(
    entities = [ContactEntity::class, PhoneNumberEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun contactDao(): ContactDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "contacts_database.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
