package app.chirkut.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** The first community's database. It also holds the own profile and the settings. */
const val MAIN_DATABASE = "chirkut.db"
private const val VERSION_3 = 3
private const val VERSION_4 = 4
private const val VERSION_5 = 5
private const val VERSION_6 = 6
private const val VERSION_7 = 7
private const val VERSION_8 = 8
private const val VERSION_9 = 9
private const val VERSION_10 = 10
private const val VERSION_11 = 11
private const val VERSION_12 = 12

@Database(
    entities = [
        OwnProfile::class,
        StoredSetting::class,
        CommunityRecord::class,
        MemberRecord::class,
        StoredChat::class,
        StoredChatMember::class,
        StoredReceipt::class,
        StoredMessage::class,
        StoredVote::class,
        StoredGoing::class,
        StoredReaction::class,
        StoredChatSkin::class,
        StoredKeyPackage::class,
        StoredItem::class,
        CallHistoryEntry::class,
        OutsideContact::class,
        GuestChat::class
    ],
    version = VERSION_12,
    exportSchema = true
)
@TypeConverters(SealedFileConverter::class)
abstract class ChirkutDatabase : RoomDatabase() {
    abstract fun ownProfile(): OwnProfileDao

    abstract fun settings(): StoredSettingDao

    abstract fun community(): CommunityDao

    abstract fun communityMembers(): CommunityMemberDao

    abstract fun chatDao(): ChatDao

    abstract fun chatMemberDao(): ChatMemberDao

    abstract fun messageDao(): MessageDao

    abstract fun voteDao(): VoteDao

    abstract fun chatSkinDao(): ChatSkinDao

    abstract fun messengerDao(): MessengerDao

    abstract fun callHistory(): CallHistoryDao
}

// Version 4: a member's profile photo, kept as JSON; members stored before have none.
private val MIGRATION_3_4 = object : Migration(VERSION_3, VERSION_4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE community_member ADD COLUMN photo TEXT")
    }
}

// Version 5: how far each member of a chat has received and seen this member's messages.
private val MIGRATION_4_5 = object : Migration(VERSION_4, VERSION_5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS receipt (chatId TEXT NOT NULL, memberKey TEXT NOT NULL, " +
                "receivedUpTo INTEGER NOT NULL, readUpTo INTEGER NOT NULL, " +
                "PRIMARY KEY(chatId, memberKey))"
        )
    }
}

// Version 6: reactions to messages, the skin of a chat, and received items still to handle.
private val MIGRATION_5_6 = object : Migration(VERSION_5, VERSION_6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS reaction (messageId TEXT NOT NULL, " +
                "memberKey TEXT NOT NULL, chatId TEXT NOT NULL, emoji TEXT NOT NULL, " +
                "at INTEGER NOT NULL, PRIMARY KEY(messageId, memberKey))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS chat_skin (chatId TEXT NOT NULL, shared TEXT, own TEXT, " +
                "PRIMARY KEY(chatId))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS inbox (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "chatId TEXT NOT NULL, senderKey TEXT NOT NULL, receivedAt INTEGER NOT NULL, " +
                "content BLOB NOT NULL)"
        )
    }
}

// Version 7: people of other communities this member writes to.
private val MIGRATION_6_7 = object : Migration(VERSION_6, VERSION_7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS outside_contact (memberKey TEXT NOT NULL, " +
                "name TEXT NOT NULL, deliveryToken BLOB NOT NULL, removed INTEGER NOT NULL, " +
                "origin TEXT NOT NULL, community TEXT NOT NULL, PRIMARY KEY(memberKey))"
        )
    }
}

// Version 8: the people with no community this member lent a mailbox to.
private val MIGRATION_7_8 = object : Migration(VERSION_7, VERSION_8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS guest_chat (guestKey TEXT NOT NULL, " +
                "endsAt INTEGER NOT NULL, ended INTEGER NOT NULL, PRIMARY KEY(guestKey))"
        )
    }
}

// Version 9: the founder and backup home of a community and the state of its admin records.
private val MIGRATION_8_9 = object : Migration(VERSION_8, VERSION_9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val counters = listOf("recordCount", "onBackup", "unreachableSince", "moveNotice")
        for (column in counters) {
            db.execSQL("ALTER TABLE community ADD COLUMN $column INTEGER NOT NULL DEFAULT 0")
        }
        db.execSQL("ALTER TABLE community ADD COLUMN founderKey TEXT")
        db.execSQL("ALTER TABLE community ADD COLUMN backupAddress TEXT")
    }
}

// Version 10: the name this phone's owner chose for a member.
private val MIGRATION_9_10 = object : Migration(VERSION_9, VERSION_10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE community_member ADD COLUMN customName TEXT")
    }
}

// Version 11: why a call was not taken, and whether a missed call was looked at. The calls
// noted before count as looked at.
private val MIGRATION_10_11 = object : Migration(VERSION_10, VERSION_11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE call_history ADD COLUMN failure TEXT")
        db.execSQL("ALTER TABLE call_history ADD COLUMN seen INTEGER NOT NULL DEFAULT 1")
    }
}

// Version 12: a phone can move more than once, so the home in use is kept by its address
// instead of a mark; and what is known of a planned or done deletion.
private val MIGRATION_11_12 = object : Migration(VERSION_11, VERSION_12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (column in listOf("movedTo", "deletedBy", "copyAskedBy")) {
            db.execSQL("ALTER TABLE community ADD COLUMN $column TEXT")
        }
        for (column in listOf("deletesAt", "copyHintSeen", "gone")) {
            db.execSQL("ALTER TABLE community ADD COLUMN $column INTEGER NOT NULL DEFAULT 0")
        }
        db.execSQL("UPDATE community SET movedTo = backupAddress WHERE onBackup = 1")
        db.execSQL("ALTER TABLE community DROP COLUMN onBackup")
    }
}

/**
 * Opens the database in [file], which SQLCipher keeps encrypted on disk as a whole. All files
 * have the same passphrase.
 */
fun openChirkutDatabase(context: Context, file: String): ChirkutDatabase {
    System.loadLibrary("sqlcipher")
    val passphrase = DatabaseKey(context).passphrase()
    return Room.databaseBuilder(context, ChirkutDatabase::class.java, file)
        .openHelperFactory(SupportOpenHelperFactory(passphrase))
        .addMigrations(
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12
        )
        // No fallback that wipes the data: a new version without its upgrade step stops
        // the app with Room's error instead of deleting the community, chats and profile.
        .build()
}
