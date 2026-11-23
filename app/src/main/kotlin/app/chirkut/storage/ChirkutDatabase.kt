package app.chirkut.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

private const val DATABASE_FILE = "chirkut.db"
private const val VERSION_3 = 3
private const val VERSION_4 = 4

@Database(
    entities = [
        OwnProfile::class,
        StoredSetting::class,
        CommunityRecord::class,
        MemberRecord::class,
        StoredChat::class,
        StoredChatMember::class,
        StoredMessage::class,
        StoredVote::class,
        StoredGoing::class,
        StoredKeyPackage::class,
        CallHistoryEntry::class
    ],
    version = VERSION_4,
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

    abstract fun keyPackageDao(): KeyPackageDao

    abstract fun callHistory(): CallHistoryDao
}

// Version 4: a member's profile photo, kept as JSON; members stored before have none.
private val MIGRATION_3_4 = object : Migration(VERSION_3, VERSION_4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE community_member ADD COLUMN photo TEXT")
    }
}

/** Opens the database, which SQLCipher keeps encrypted on disk as a whole. */
fun openChirkutDatabase(context: Context): ChirkutDatabase {
    System.loadLibrary("sqlcipher")
    val passphrase = DatabaseKey(context).passphrase()
    return Room.databaseBuilder(context, ChirkutDatabase::class.java, DATABASE_FILE)
        .openHelperFactory(SupportOpenHelperFactory(passphrase))
        .addMigrations(MIGRATION_3_4)
        // No fallback that wipes the data: a new version without its upgrade step stops
        // the app with Room's error instead of deleting the community, chats and profile.
        .build()
}
