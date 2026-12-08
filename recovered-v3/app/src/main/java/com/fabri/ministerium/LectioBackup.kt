package com.fabri.ministerium

import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable encrypted snapshot. The password and decoded bytes are never written to disk. */
internal object LectioBackup {
    const val LIMIT = 16 * 1024 * 1024
    private const val ROUNDS = 600_000
    private val header = "MLBX1".toByteArray(Charsets.US_ASCII)
    private val random = SecureRandom()

    fun encrypt(entries: List<LectioEntry>, password: CharArray): ByteArray {
        val rows = JSONArray()
        entries.forEach { item ->
            rows.put(JSONObject().apply {
                put("id", item.id); put("created", item.created); put("updated", item.updated)
                put("title", item.title); put("mode", item.mode); put("celebration", item.celebration)
                put("date", item.date); put("reference", item.reference); put("edition", item.edition)
                put("anchor", item.anchor); put("passage", item.passage); put("steps", JSONArray(item.steps))
                put("stage", item.stage); put("state", item.state); put("tags", item.tags); put("favorite", item.favorite)
            })
        }
        val content = rows.toString().toByteArray()
        try {
            require(content.size <= LIMIT - 64)
            val salt = ByteArray(16).also(random::nextBytes)
            val nonce = ByteArray(12).also(random::nextBytes)
            val parameters = header + salt + nonce
            return parameters + cipher(Cipher.ENCRYPT_MODE, password, salt, nonce, parameters).doFinal(content)
        } finally { content.fill(0) }
    }

    fun decrypt(file: ByteArray, password: CharArray): List<LectioEntry> {
        val offset = header.size + 28
        require(file.size in (offset + 16)..LIMIT && file.copyOfRange(0, header.size).contentEquals(header))
        val salt = file.copyOfRange(header.size, header.size + 16)
        val nonce = file.copyOfRange(header.size + 16, offset)
        val content = cipher(Cipher.DECRYPT_MODE, password, salt, nonce, file.copyOfRange(0, offset))
            .doFinal(file, offset, file.size - offset)
        try {
            val rows = JSONArray(content.toString(Charsets.UTF_8))
            val ids = mutableSetOf<String>()
            return List(rows.length()) { index ->
                val record = rows.getJSONObject(index)
                val id = java.util.UUID.fromString(record.getString("id")).toString()
                require(ids.add(id))
                val steps = record.getJSONArray("steps")
                require(steps.length() == LectioStage.entries.size)
                val stage = record.getInt("stage")
                require(stage in LectioStage.entries.indices)
                val mode = record.getString("mode")
                val state = record.getString("state")
                val created = record.getLong("created")
                val updated = record.getLong("updated")
                require(mode in setOf("litúrgica", "libre") && state in setOf("en curso", "pausada", "concluida")
                    && created > 0 && updated > 0)
                LectioEntry(id, created, updated, record.getString("title"), mode, record.getString("celebration"),
                    record.getString("date"), record.getString("reference"), record.getString("edition"),
                    record.getString("anchor"), record.getString("passage"), List(steps.length()) { steps.getString(it) },
                    stage, if (state == "en curso") "pausada" else state, record.getString("tags"), record.getBoolean("favorite"))
            }
        } finally { content.fill(0) }
    }

    private fun cipher(mode: Int, password: CharArray, salt: ByteArray, nonce: ByteArray, aad: ByteArray): Cipher {
        require(password.size in 12..256)
        val spec = PBEKeySpec(password, salt, ROUNDS, 256)
        val key = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
            finally { spec.clearPassword() }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
                updateAAD(aad)
            }
        } finally { key.fill(0) }
    }
}
