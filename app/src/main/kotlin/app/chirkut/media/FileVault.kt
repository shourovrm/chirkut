package app.chirkut.media

import app.chirkut.community.FilesAndRelays
import app.chirkut.messaging.SealedFile
import java.io.File
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The server keeps at most 16 MB per file; sealing adds the nonce and the tag.
private const val MAX_FILE_BYTES = 16 * 1024 * 1024 - 28

class FileTooLargeException(val bytes: Long) : Exception("a file of $bytes bytes is too large")

/**
 * Sends files sealed and shows received ones. A file is opened into the app's files once and
 * reused after that.
 */
class FileVault(private val folder: File, private val server: FilesAndRelays) {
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
        SealedFile(fileId, encoder.encodeToString(key), plain.name, plain.length(), mimeType(plain))
    }

    /**
     * The file on this phone. Downloads and opens it the first time. Throws ServerException,
     * java.io.IOException or java.security.GeneralSecurityException when that fails.
     */
    suspend fun open(file: SealedFile): File = withContext(Dispatchers.IO) {
        val local = localFile(file.fileId, file.name)
        if (!local.exists()) {
            val key = Base64.getUrlDecoder().decode(file.fileKey)
            val partial = File(local.path + ".part")
            partial.writeBytes(FileSeal.open(server.downloadFile(file.fileId), key))
            check(partial.renameTo(local)) { "cannot move $partial" }
        }
        local
    }

    private fun localFile(fileId: String, name: String): File {
        val directory = File(folder, fileId)
        check(directory.isDirectory || directory.mkdirs()) { "cannot create $directory" }
        return File(directory, File(name).name)
    }
}
