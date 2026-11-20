package app.chirkut.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

private const val DATABASE_FILE = "chirkut.db"

@Database(
    entities = [OwnProfile::class, StoredSetting::class],
    version = 1,
    exportSchema = false
)
abstract class ChirkutDatabase : RoomDatabase() {
    abstract fun ownProfile(): OwnProfileDao

    abstract fun settings(): StoredSettingDao
}

/** Opens the database, which SQLCipher keeps encrypted on disk as a whole. */
fun openChirkutDatabase(context: Context): ChirkutDatabase {
    System.loadLibrary("sqlcipher")
    val passphrase = DatabaseKey(context).passphrase()
    return Room.databaseBuilder(context, ChirkutDatabase::class.java, DATABASE_FILE)
        .openHelperFactory(SupportOpenHelperFactory(passphrase))
        .build()
}
