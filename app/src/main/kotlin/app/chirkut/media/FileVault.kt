package app.chirkut.media

import android.util.Log
import app.chirkut.community.CommunityAddress
import app.chirkut.community.FilesAndRelays
import app.chirkut.community.ServerException
import app.chirkut.messaging.SealedFile
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The server keeps at most 30 MB per file; sealing adds the nonce and the tag.
const val MAX_FILE_BYTES = 30 * 1024 * 1024 - 28L

class FileTooLargeException(val bytes: Long) : Exception("a file of $bytes bytes is too large")

private val fileIdPattern = Regex("""[\w-]{1,64}""")

/**
 * Sends files sealed and shows received ones. A file is opened into the app's files once and
 * reused after that. A file can be at [home] or with a contact in another community; from
 * anywhere else it is not fetched, so nobody can make this phone contact a server of theirs.
 */
class FileVault(
    private val folder: File,
    private val home: CommunityAddress,
    private val server: FilesAndRelays,
    private val contactLivesAt: suspend (CommunityAddress) -> Boolean
) {
    private val encoder = Base64.getUrlEncoder().withoutPadding()

    /**
     * Seals and uploads a file of this phone. The plain copy is kept under the new file id,
     * so showing the message the person just sent needs no download.
     */
    suspend fun upload(plain: File): SealedFile = withContext(Dispatchers.IO) {
        if (plain.length() > MAX_FILE_BYTES) throw FileTooLargeException(plain.length())
        val key = FileSeal.newKey()
        val fileId = server.uploadFile(FileSeal.seal(plain.readBytes(), key))
        plain.copyTo(localFile(fileId, plain.name))
        SealedFile(
            fileId,
            encoder.encodeToString(key),
            plain.name,
            plain.length(),
            mimeType(plain),
            home
        )
    }

    /** Whether the file is known to be in this member's own community. */
    fun holds(file: SealedFile): Boolean = file.home?.community == home.community

    /**
     * The file on this phone. Downloads and opens it the first time. Throws ServerException,
     * java.io.IOException or java.security.GeneralSecurityException when that fails.
     */
    suspend fun open(file: SealedFile): File = withContext(Dispatchers.IO) {
        // The id comes from the sender and becomes the name of a folder here.
        if (!fileIdPattern.matches(file.fileId)) throw IOException("the file id is not valid")
        val local = localFile(file.fileId, file.name)
        if (!local.exists()) {
            val key = Base64.getUrlDecoder().decode(file.fileKey)
            val partial = File(local.path + ".part")
            val sealed = server.downloadFile(file.fileId, otherHomeOf(file))
            partial.writeBytes(FileSeal.open(sealed, key))
            check(partial.renameTo(local)) { "cannot move $partial" }
        }
        local
    }

    // Null when the file is in this community, as it is when the sender's version does not say.
    // The id is compared, because one community can be reached at several addresses.
    private suspend fun otherHomeOf(file: SealedFile): CommunityAddress? {
        val address = file.home
        if (address == null || address.community == home.community) return null
        if (!contactLivesAt(address)) throw IOException("the file is on an unknown server")
        return address
    }

    private fun localFile(fileId: String, name: String): File {
        val directory = File(folder, fileId)
        check(directory.isDirectory || directory.mkdirs()) { "cannot create $directory" }
        return File(directory, File(name).name)
    }
}

/** The file on this phone, or null when it could not be fetched or read. */
suspend fun FileVault.openOrNull(file: SealedFile): File? = try {
    open(file)
} catch (e: ServerException) {
    notOpened(file, e)
} catch (e: IOException) {
    notOpened(file, e)
} catch (e: GeneralSecurityException) {
    notOpened(file, e)
}

private fun notOpened(file: SealedFile, cause: Exception): File? {
    Log.w("FileVault", "cannot open file " + file.fileId, cause)
    return null
}
