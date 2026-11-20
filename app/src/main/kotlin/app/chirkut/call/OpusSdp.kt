package app.chirkut.call

private val OPUS_RTPMAP = Regex("""a=rtpmap:(\d+) opus/48000/2""")
private const val LINE_END = "\r\n"
private const val PROTECTION = "useinbandfec=1;usedtx=1"

/**
 * Asks the other phone to protect our voice on a weak network, by editing the Opus line of
 * our own description before it is sent. useinbandfec=1 makes every packet carry a rough
 * copy of the one before, so a lost packet leaves no gap in the voice. usedtx=1 stops
 * sending while nobody speaks, which saves data for the moments that matter.
 */
fun withOpusProtection(sdp: String): String {
    val payload = OPUS_RTPMAP.find(sdp)?.groupValues?.get(1)
        ?: error("The call description has no Opus audio")
    val lines = sdp.split(LINE_END).toMutableList()
    val fmtp = lines.indexOfFirst { it.startsWith("a=fmtp:$payload ") }
    if (fmtp >= 0) {
        lines[fmtp] = protectedFormat(lines[fmtp])
    } else {
        val rtpmap = lines.indexOfFirst { it.startsWith("a=rtpmap:$payload ") }
        lines.add(rtpmap + 1, "a=fmtp:$payload $PROTECTION")
    }
    return lines.joinToString(LINE_END)
}

private fun protectedFormat(fmtpLine: String): String {
    val head = fmtpLine.substringBefore(' ')
    val others = fmtpLine.substringAfter(' ').split(';').filter {
        !it.startsWith("useinbandfec=") && !it.startsWith("usedtx=")
    }
    return head + " " + (others + PROTECTION).joinToString(";")
}
