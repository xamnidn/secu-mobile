package com.secu.app.domain

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

object CryptoEngine {

    const val MAX_LENGTH = 128
    const val SYMBOLS = "!@#\$%^&*()_+-=[]{}|;:,.<>?/~"

    private const val ITERATIONS = 3
    private const val MEMORY = 65536
    private const val PARALLELISM = 4
    private const val HASH_LENGTH = 32

    fun buildCharset(upper: Boolean, lower: Boolean, numbers: Boolean, symbols: Boolean): String {
        val sb = StringBuilder()
        if (upper) sb.append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
        if (lower) sb.append("abcdefghijklmnopqrstuvwxyz")
        if (numbers) sb.append("0123456789")
        if (symbols) sb.append(SYMBOLS)
        require(sb.isNotEmpty()) { "At least one character set must be selected" }
        return sb.toString()
    }

    fun requiredSets(upper: Boolean, lower: Boolean, numbers: Boolean, symbols: Boolean): List<String> {
        val sets = ArrayList<String>(4)
        if (upper) sets.add("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
        if (lower) sets.add("abcdefghijklmnopqrstuvwxyz")
        if (numbers) sets.add("0123456789")
        if (symbols) sets.add(SYMBOLS)
        return sets
    }

    fun derivePassword(
        masterPassword: String,
        salt: String,
        length: Int,
        upper: Boolean,
        lower: Boolean,
        numbers: Boolean,
        symbols: Boolean
    ): String {
        val charset = buildCharset(upper, lower, numbers, symbols)
        val required = requiredSets(upper, lower, numbers, symbols)
        return derivePassword(masterPassword, salt, charset, length, required)
    }

    fun derivePassword(
        masterPassword: String,
        salt: String,
        charset: String,
        length: Int,
        requiredSets: List<String> = emptyList()
    ): String {
        require(charset.isNotEmpty()) { "Charset must not be empty" }
        require(length in 1..MAX_LENGTH) { "Password length must be between 1 and $MAX_LENGTH" }

        val passwordBytes = masterPassword.toByteArray(StandardCharsets.UTF_8)
        val saltBytes = salt.toByteArray(StandardCharsets.UTF_8)
        val hash = ByteArray(HASH_LENGTH)

        try {
            val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withIterations(ITERATIONS)
                .withMemoryAsKB(MEMORY)
                .withParallelism(PARALLELISM)
                .withSalt(saltBytes)
                .build()

            val generator = Argon2BytesGenerator()
            generator.init(params)
            generator.generateBytes(passwordBytes, hash)

            val chars = expandPassword(hash, charset, length)
            if (requiredSets.isNotEmpty()) {
                enforceClasses(hash, chars, requiredSets)
            }
            return chars.joinToString("")
        } finally {
            passwordBytes.fill(0)
            saltBytes.fill(0)
            hash.fill(0)
        }
    }

    private fun expandPassword(seedBytes: ByteArray, charset: String, length: Int): MutableList<Char> {
        val charsetChars = charset.toCharArray()
        val threshold = (256 / charsetChars.size) * charsetChars.size
        val ascii = StandardCharsets.US_ASCII
        val context = seedBytes +
            "|len:".toByteArray(ascii) +
            byteArrayOf((length ushr 8).toByte(), length.toByte()) +
            "|".toByteArray(ascii)

        val password = ArrayList<Char>(length)
        var counter = 0

        while (password.size < length) {
            val counterBytes = ByteBuffer.allocate(4).putInt(counter).array()
            val digest = MessageDigest.getInstance("SHA-256").digest(context + counterBytes)

            for (byte in digest) {
                val unsigned = byte.toInt() and 0xFF
                if (unsigned < threshold) {
                    password.add(charsetChars[unsigned % charsetChars.size])
                    if (password.size == length) break
                }
            }
            counter++
            if (counter > 10000) {
                throw IllegalStateException("Password expansion exhausted iteration limit")
            }
        }
        return password
    }

    private fun enforceClasses(seedBytes: ByteArray, chars: MutableList<Char>, requiredSets: List<String>) {
        val length = chars.size
        if (length == 0) return

        val original = requiredSets.toList()
        val active: List<String> = if (original.size > length) {
            val offset = ((ByteBuffer.wrap(seedBytes, 0, 4).int.toLong() and 0xFFFFFFFFL) %
                original.size.toLong()).toInt()
            List(length) { i -> original[(offset + i) % original.size] }
        } else {
            original
        }

        fun classOf(ch: Char): Int {
            for (idx in active.indices) {
                if (ch in active[idx]) return idx
            }
            return -1
        }

        for (step in active.indices) {
            val members = active[step]
            if (chars.any { it in members }) continue

            val counts = IntArray(active.size)
            for (c in chars) {
                val idx = classOf(c)
                if (idx >= 0) counts[idx]++
            }

            var candidates = chars.indices.filter { i ->
                val idx = classOf(chars[i])
                idx >= 0 && counts[idx] > 1
            }
            if (candidates.isEmpty()) {
                candidates = chars.indices.toList()
            }

            val pool = members.toSet().joinToString("")
            val pos = candidates[pick(seedBytes, "class-pos", step, candidates.size)]
            val pickChar = pool[pick(seedBytes, "class-chr", step, pool.length)]
            chars[pos] = pickChar
        }
    }

    private fun pick(seedBytes: ByteArray, tag: String, step: Int, modulo: Int): Int {
        val ascii = StandardCharsets.US_ASCII
        val material = seedBytes +
            "|".toByteArray(ascii) +
            tag.toByteArray(ascii) +
            "|".toByteArray(ascii) +
            byteArrayOf((step ushr 8).toByte(), step.toByte(), 0, 0)

        val digest = MessageDigest.getInstance("SHA-256").digest(material)
        val value = ByteBuffer.wrap(digest, 0, 8).long
        return java.lang.Long.remainderUnsigned(value, modulo.toLong()).toInt()
    }
}
