package com.reguchatai.llamaandroid.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.reguchatai.llamaandroid.data.db.dao.ChatDao
import com.reguchatai.llamaandroid.data.db.dao.MessageDao
import com.reguchatai.llamaandroid.data.db.entity.Chat
import com.reguchatai.llamaandroid.data.db.entity.Message

@Database(
    entities = [
        Chat::class,
        Message::class
    ],
    version = 2,
    exportSchema = true
)
abstract class ChatDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao

    companion object {
        private const val DATABASE_NAME = "chat_database"

        @Volatile
        private var INSTANCE: ChatDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS index_messages_timestamp 
                    ON messages(timestamp)
                """)
                
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS index_chats_timestamp 
                    ON chats(timestamp)
                """)
            }
        }

        fun getDatabase(context: Context): ChatDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ChatDatabase::class.java,
                    DATABASE_NAME
                )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()  // Changed this line
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .build()
                
                INSTANCE = instance
                instance
            }
        }

        fun destroyInstance() {
            INSTANCE = null
        }
    }
}