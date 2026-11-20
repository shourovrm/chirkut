package app.chirkut.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

private const val DATABASE_FILE = "chirkut.db"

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
    version = 3,
    exportSchema = false
)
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

/** Opens the database, which SQLCipher keeps encrypted on disk as a whole. */
fun openChirkutDatabase(context: Context): ChirkutDatabase {
    System.loadLibrary("sqlcipher")
    val passphrase = DatabaseKey(context).passphrase()
    return Room.databaseBuilder(context, ChirkutDatabase::class.java, DATABASE_FILE)
        .openHelperFactory(SupportOpenHelperFactory(passphrase))
        // No version has been released, so a changed table layout starts the database
        // again. Before the first release this becomes real migrations.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
