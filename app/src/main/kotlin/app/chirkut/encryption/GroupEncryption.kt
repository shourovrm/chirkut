package app.chirkut.encryption

import com.vitorpamplona.crypto.curve25519.Ed25519KeyPair
import com.vitorpamplona.mls.codec.TlsReader
import com.vitorpamplona.mls.group.MlsGroup
import com.vitorpamplona.mls.group.MlsGroupState
import com.vitorpamplona.mls.group.ProcessedMessage
import com.vitorpamplona.mls.messages.KeyPackageBundleCodec
import com.vitorpamplona.mls.messages.MlsKeyPackage
import com.vitorpamplona.mls.tree.Credential
import com.vitorpamplona.mls.tree.Extension
import com.vitorpamplona.mls.tree.LeafNode

// This file is the only place that touches the MLS library (mls-kmp). The rest of the
// app sees bytes in and bytes out, so the library can be replaced without touching it.
// README.md records why: the library is young and unaudited.

/**
 * An invitation to add this phone to a group. Only publicBytes leaves the phone. It is used
 * once, unless it is a last-resort package (see GroupEncryption.isLastResort).
 */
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
    /** Each key package must be signed with the identity key of the member it is offered for. */
    fun add(memberKeys: List<ByteArray>, keyPackages: List<ByteArray>): NewMembers {
        require(memberKeys.size == keyPackages.size) {
            "each key package needs its member's key"
        }
        for ((memberKey, keyPackage) in memberKeys.zip(keyPackages)) {
            require(leafOf(keyPackage).signatureKey.contentEquals(memberKey)) {
                "a key package is not signed with the identity key of its member"
            }
        }
        val result = group.addMembers(keyPackages)
        val welcome = checkNotNull(result.welcomeBytes) { "adding members produced no welcome" }
        return NewMembers(result.framedCommitBytes, welcome)
    }

    /** Takes [memberKeys] out of the chat. The commit goes to the members who stay. */
    fun remove(memberKeys: List<ByteArray>): ByteArray {
        for ((leafIndex, _) in group.members()) {
            val identity = identityAt(leafIndex)
            if (memberKeys.any { it.contentEquals(identity) }) group.proposeRemove(leafIndex)
        }
        return group.commit().framedCommitBytes
    }

    fun encrypt(content: ByteArray): ByteArray = group.encrypt(content)

    fun receive(bytes: ByteArray): Received = when (val processed = group.processMessage(bytes)) {
        is ProcessedMessage.Application -> Received.Message(
            processed.message.content,
            identityAt(processed.message.senderLeafIndex)
        )
        else -> {
            requireMembersSigned()
            Received.MembershipChanged
        }
    }

    /** The identities of everyone in the chat, this member included. */
    fun members(): List<ByteArray> = group.members().map { (leafIndex, _) -> identityAt(leafIndex) }

    private fun identityAt(leafIndex: Int): ByteArray =
        checkNotNull(group.memberIdentity(leafIndex)) { "member $leafIndex has no identity" }

    /** A member's leaf must be signed with the identity key its credential names. */
    private fun requireMembersSigned() {
        for ((leafIndex, leaf) in group.members()) {
            require(leaf.signatureKey.contentEquals(identityAt(leafIndex))) {
                "member $leafIndex is not signed with its identity key"
            }
        }
    }

    /** Holds every secret of this member in this chat. Store it only in the encrypted database. */
    fun save(): ByteArray = group.saveState().encodeTls()

    companion object {
        fun newKeyPackage(identity: Identity) = createKeyPackage(identity, emptyList())

        /**
         * A package the server hands out again and again when the one-use ones are gone, so
         * nobody becomes unreachable. The phone keeps it after joining a chat with it.
         */
        fun newLastResortKeyPackage(identity: Identity) = createKeyPackage(
            identity,
            listOf(Extension(MlsKeyPackage.LAST_RESORT_EXTENSION_TYPE, ByteArray(0)))
        )

        private fun createKeyPackage(
            identity: Identity,
            keyPackageExtensions: List<Extension>
        ): OwnKeyPackage {
            val bundle = MlsGroup.createKeyPackage(
                identity = identity.publicKey,
                leafSignatureKeyPair = Ed25519KeyPair(identity.privateKey, identity.publicKey),
                keyPackageExtensions = keyPackageExtensions
            )
            return OwnKeyPackage(
                bundle.keyPackage.toTlsBytes(),
                KeyPackageBundleCodec.encode(bundle)
            )
        }

        /** True for a package made by newLastResortKeyPackage. */
        fun isLastResort(keyPackage: ByteArray): Boolean = packageOf(keyPackage).isLastResort()

        /** True when a stored key package is signed with the identity key its credential names. */
        fun isSignedWithItsIdentity(keyPackage: ByteArray): Boolean {
            val leaf = leafOf(keyPackage)
            val credential = leaf.credential as? Credential.Basic ?: return false
            return leaf.signatureKey.contentEquals(credential.identity)
        }

        private fun packageOf(keyPackage: ByteArray): MlsKeyPackage =
            MlsKeyPackage.decodeTls(TlsReader(keyPackage, 0, keyPackage.size))

        private fun leafOf(keyPackage: ByteArray): LeafNode = packageOf(keyPackage).leafNode

        fun create(identity: Identity) = GroupEncryption(
            MlsGroup.create(identity = identity.publicKey, signingKey = identity.privateKey)
        )

        fun join(welcome: ByteArray, own: OwnKeyPackage): GroupEncryption {
            val bundle = KeyPackageBundleCodec.decode(own.privateBytes)
            val joined = GroupEncryption(MlsGroup.processWelcome(welcome, bundle))
            joined.requireMembersSigned()
            return joined
        }

        fun restore(saved: ByteArray) =
            GroupEncryption(MlsGroup.restore(MlsGroupState.decodeTls(saved)))
    }
}
