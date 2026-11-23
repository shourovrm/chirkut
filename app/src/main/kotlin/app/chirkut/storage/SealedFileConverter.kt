package app.chirkut.storage

import androidx.room.TypeConverter
import app.chirkut.messaging.SealedFile
import app.chirkut.messaging.file
import app.chirkut.messaging.putFile
import org.json.JSONObject

/** Keeps a SealedFile in one TEXT column as JSON, the same fields a message carries. */
class SealedFileConverter {
    @TypeConverter
    fun toJson(file: SealedFile?): String? = file?.let { JSONObject().putFile(it).toString() }

    @TypeConverter
    fun fromJson(json: String?): SealedFile? = json?.let { JSONObject(it).file() }
}
