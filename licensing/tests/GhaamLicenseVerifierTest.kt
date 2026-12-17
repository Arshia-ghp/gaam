package ir.ghaam.app.license

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.nio.ByteBuffer
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

class GhaamLicenseVerifierTest {
    private lateinit var keyPair: KeyPair
    private lateinit var verifier: GhaamLicenseVerifier

    @Before
    fun setUp() {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"))
        keyPair = generator.generateKeyPair()
        verifier = GhaamLicenseVerifier(Base64.getEncoder().encodeToString(keyPair.public.encoded))
    }

    @Test
    fun acceptsValidNinetyDayGhaamCode() {
        val verified = verifier.verify(createCode())
        assertNotNull(verified)
        assertEquals(90, verified!!.durationDays)
        assertEquals(16, verified.id.length)
    }

    @Test
    fun rejectsModifiedSignature() {
        val parts = createCode().split('.')
        val signature = Base64.getUrlDecoder().decode(parts[2])
        signature[signature.lastIndex] = (signature.last().toInt() xor 1).toByte()
        val modified = parts[0] + "." + parts[1] + "." +
            Base64.getUrlEncoder().withoutPadding().encodeToString(signature)
        assertNull(verifier.verify(modified))
    }

    @Test
    fun rejectsWrongProductMarkerEvenWhenPayloadIsSigned() {
        val payload = createPayload(magic = byteArrayOf(88, 88, 88, 88))
        assertNull(verifier.verify(signPayload(payload)))
    }

    @Test
    fun rejectsUnsupportedDuration() {
        val payload = createPayload(days = 30)
        assertNull(verifier.verify(signPayload(payload)))
    }

    private fun createCode(): String = signPayload(createPayload())

    private fun createPayload(
        magic: ByteArray = byteArrayOf(71, 65, 65, 77),
        days: Int = 90
    ): ByteArray {
        val serial = ByteArray(8) { (it + 1).toByte() }
        return ByteBuffer.allocate(14)
            .put(magic)
            .put(1)
            .put(days.toByte())
            .put(serial)
            .array()
    }

    private fun signPayload(payload: ByteArray): String {
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(keyPair.private)
        signer.update(payload)
        val signature = signer.sign()
        return "GHAAM1." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload) + "." +
            Base64.getUrlEncoder().withoutPadding().encodeToString(signature)
    }
}
