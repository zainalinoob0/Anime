package com.example.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Serializable
data class SecurityQuestionRecord(
    val question: String,
    val salt: String,
    val hash: String
)

object AdultContentLock {
    private const val SALT_LEN = 16
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private val random = SecureRandom()
    private val json = Json { ignoreUnknownKeys = true }

    val defaultSecurityQuestions = listOf(
        "What was the title of your first favorite anime?",
        "What was the name of your first childhood pet or character?",
        "In what city or hometown were you born?",
        "What was the first video game you ever completed?",
        "What was your childhood nickname or handle?"
    )

    fun generateSaltHex(): String {
        val bytes = ByteArray(SALT_LEN)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSecret(value: String, saltHex: String): String {
        val salt = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val normalized = value.trim().lowercase().toCharArray()
        val spec = PBEKeySpec(normalized, salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val digest = factory.generateSecret(spec).encoded
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
    }

    fun buildQuestionsJson(qa: List<Pair<String, String>>): String {
        require(qa.size >= 3) { "Please provide 3 security questions and answers." }
        val payload = qa.take(3).map { (q, a) ->
            require(q.isNotBlank() && a.isNotBlank()) { "All 3 security questions must have answers." }
            val salt = generateSaltHex()
            SecurityQuestionRecord(q.trim(), salt, hashSecret(a, salt))
        }
        return json.encodeToString(payload)
    }

    fun parseQuestionPrompts(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<SecurityQuestionRecord>>(raw).map { it.question }
        }.getOrDefault(emptyList())
    }

    fun verifySecurityAnswers(raw: String?, answers: List<String>): Boolean {
        if (raw.isNullOrBlank() || answers.size != 3) return false
        val records = runCatching { json.decodeFromString<List<SecurityQuestionRecord>>(raw) }.getOrNull() ?: return false
        if (records.size != 3) return false
        return records.zip(answers).all { (rec, ans) ->
            constantTimeEquals(hashSecret(ans, rec.salt), rec.hash)
        }
    }
}
