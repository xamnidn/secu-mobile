package com.secu.app.data

import java.text.Normalizer
import java.util.Locale

/**
 * Normalizes service or website names into a canonical form before they are
 * used as input for password generation.
 *
 * The canonical pipeline:
 *   1. Trim leading/trailing whitespace
 *   2. Validate: reject blank input and Unicode category C characters
 *   3. Unicode NFC normalization (compose precomposed characters)
 *   4. Lowercase using [Locale.ROOT] (locale-independent)
 *   5. Reject ':' because it is the field delimiter in the SECU salt
 */
object ServiceNormalizer {

    private const val FORBIDDEN_CHAR = ':'

    fun normalize(raw: String): String {
        val stripped = raw.trim()
        require(stripped.isNotEmpty()) { "Service name must not be blank" }
        require(!containsCategoryC(stripped)) { "Service name must not contain control characters." }

        val normalized = Normalizer.normalize(stripped, Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)
        require(FORBIDDEN_CHAR !in normalized) {
            "Service name must not contain '$FORBIDDEN_CHAR'"
        }
        return normalized
    }

    /**
     * Returns a preview of the normalized form when NFC changes the input.
     * Invalid input returns an empty string.
     */
    fun preview(raw: String): String {
        return try {
            val normalized = normalize(raw)
            val trimmedLower = raw.trim().lowercase(Locale.ROOT)
            if (normalized == trimmedLower) "" else normalized
        } catch (_: IllegalArgumentException) {
            ""
        }
    }

    private fun containsCategoryC(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            if (isCategoryC(Character.getType(codePoint))) return true
            index += Character.charCount(codePoint)
        }
        return false
    }

    private fun isCategoryC(type: Int): Boolean {
        return type == Character.CONTROL.toInt() ||
            type == Character.FORMAT.toInt() ||
            type == Character.SURROGATE.toInt() ||
            type == Character.PRIVATE_USE.toInt() ||
            type == Character.UNASSIGNED.toInt()
    }
}
