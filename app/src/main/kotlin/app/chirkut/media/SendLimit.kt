package app.chirkut.media

// The most a file may weigh when it is sent: the server's 30 MB less the sealing overhead.
// Same value as MAX_FILE_BYTES in FileVault.kt, which keeps it private.
const val SEND_LIMIT_BYTES = 30 * 1024 * 1024 - 28L
