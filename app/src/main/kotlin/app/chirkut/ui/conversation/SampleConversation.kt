package app.chirkut.ui.conversation

// Stand-in messages until storage and the community server exist.

const val SAMPLE_MEMBER_COUNT = 12

private const val SAMPLE_CHAT = "Building 14"

private const val WAVEFORM_PEAK = 9f

// One digit per bar: 1 is the lowest bar, 9 the highest.
private const val WAVEFORM_DIGITS = "35742968351246795312847596"

private val rina = Sender(name = "Rina Akter", colorIndex = 0)
private val kamal = Sender(name = "Kamal Uddin", colorIndex = 2)
private val tareq = Sender(name = "Tareq Hasan", colorIndex = 3)

val sampleMessages = listOf(
    ChatMessage(
        id = "1",
        sender = kamal,
        time = "8:41",
        content = PhotoContent(caption = "Tank is full again.")
    ),
    ChatMessage(
        id = "2",
        sender = rina,
        time = "8:47",
        content = TextContent("লিফট আবার চালু হয়েছে।")
    ),
    ChatMessage(
        id = "3",
        sender = kamal,
        time = "8:52",
        content = FileContent("Generator bill Nov.pdf", "PDF, 240 KB")
    ),
    ChatMessage(
        id = "4",
        sender = null,
        time = "8:55",
        content = TextContent("Thanks. I'll pay my share tonight."),
        delivery = Delivery.Read
    ),
    ChatMessage(
        id = "5",
        sender = tareq,
        time = "9:01",
        content = VoiceContent("0:42", sampleWaveform())
    ),
    ChatMessage(
        id = "6",
        sender = rina,
        time = "9:03",
        content = PollContent(
            question = "Roof cleaning day?",
            options = listOf(
                PollOption("Friday", votes = 7, ownVote = true),
                PollOption("Saturday", votes = 4)
            )
        )
    ),
    ChatMessage(
        id = "7",
        sender = null,
        time = "9:10",
        content = LinkContent(
            title = "Water supply schedule, Zone 4",
            site = "dwasa.org.bd",
            address = "https://dwasa.org.bd/zone4/schedule"
        ),
        delivery = Delivery.Read
    )
)

/** Only the Building 14 chat has sample messages; any other chat opens empty. */
fun sampleMessagesFor(chatName: String): List<ChatMessage> =
    if (chatName == SAMPLE_CHAT) sampleMessages else emptyList()

private fun sampleWaveform(): List<Float> {
    val bars = mutableListOf<Float>()
    for (digit in WAVEFORM_DIGITS) bars += digit.digitToInt() / WAVEFORM_PEAK
    return bars
}
