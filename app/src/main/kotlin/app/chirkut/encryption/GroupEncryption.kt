package app.chirkut.encryption

import com.vitorpamplona.crypto.curve25519.Ed25519KeyPair
import com.vitorpamplona.mls.group.MlsGroup
import com.vitorpamplona.mls.group.MlsGroupState
import com.vitorpamplona.mls.group.ProcessedMessage
import com.vitorpamplona.mls.messages.KeyPackageBundleCodec

// This file is the only place that touches the MLS library (mls-kmp). The rest of the
// app sees bytes in and bytes out, so the library can be replaced without touching it.
// README.md records why: the library is young and unaudited.

/** A one-use invitation to add this phone to a group. Only publicBytes leaves the phone. */
class OwnKeyPackage(val publicBytes: ByteArray, val privateBytes: ByteArray)

/** What adding members produces: commit goes to the current members, welcome to the new ones. */
class NewMembers(val commit: ByteArray, val welcome: ByteArray)

sealed interface Received {
    /** sender is the identity the sending member joined with: their public key. */
    class Message(val content: ByteArray, val sender: ByteArray) : Received

    data object MembershipChanged : Received
}

/** One encrypted chat, for two people or many. save() must be stored after every call. */
class GroupEncryption private constructor(private val group: MlsGroup) {
    fun add(memberKeyPackages: List<ByteArray>): NewMembers {
        val result = group.addMembers(memberKeyPackages)
        val welcome = checkNotNull(result.welcomeBytes) { "adding members produced no welcome" }
        return NewMembers(result.framedCommitBytes, welcome)
    }

    fun encrypt(content: ByteArray): ByteArray = group.encrypt(content)

    fun receive(bytes: ByteArray): Received = when (val processed = group.processMessage(bytes)) {
        is ProcessedMessage.Application -> Received.Message(
            processed.message.content,
            identityAt(processed.message.senderLeafIndex)
        )
        else -> Received.MembershipChanged
    }

    /** The identities of everyone in the chat, this member included. */
    fun members(): List<ByteArray> = group.members().map { (leafIndex, _) -> identityAt(leafIndex) }

    private fun identityAt(leafIndex: Int): ByteArray =
        checkNotNull(group.memberIdentity(leafIndex)) { "member $leafIndex has no identity" }

    /** Holds every secret of this member in this chat. Store it only in the encrypted database. */
    fun save(): ByteArray = group.saveState().encodeTls()

    companion object {
        fun newKeyPackage(identity: Identity): OwnKeyPackage {
            val bundle = MlsGroup.createKeyPackage(
                identity = identity.publicKey,
                leafSignatureKeyPair = Ed25519KeyPair(identity.privateKey, identity.publicKey)
            )
            return OwnKeyPackage(
                bundle.keyPackage.toTlsBytes(),
                KeyPackageBundleCodec.encode(bundle)
            )
        }

        fun create(identity: Identity) = GroupEncryption(
            MlsGroup.create(identity = identity.publicKey, signingKey = identity.privateKey)
        )

        fun join(welcome: ByteArray, own: OwnKeyPackage): GroupEncryption {
            val bundle = KeyPackageBundleCodec.decode(own.privateBytes)
            return GroupEncryption(MlsGroup.processWelcome(welcome, bundle))
        }

        fun restore(saved: ByteArray) =
            GroupEncryption(MlsGroup.restore(MlsGroupState.decodeTls(saved)))
    }
}
