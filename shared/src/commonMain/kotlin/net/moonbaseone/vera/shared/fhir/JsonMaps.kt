package net.moonbaseone.vera.shared.fhir

/** Parses a JSON object into nested maps and lists. Enough for the bundled FHIR examples. */
internal fun parseJsonMap(source: String): Map<String, Any?> {
    val parser = JsonParser(source)
    val value = parser.parseValue()
    parser.skipWs()
    if (!parser.isDone()) error("Trailing data after JSON")
    @Suppress("UNCHECKED_CAST")
    return value as? Map<String, Any?> ?: error("JSON root must be an object")
}

private class JsonParser(private val source: String) {
    private var index = 0

    fun isDone(): Boolean = index >= source.length

    fun skipWs() {
        while (index < source.length && source[index].isWhitespace()) index++
    }

    fun parseValue(): Any? {
        skipWs()
        if (index >= source.length) error("Unexpected end of JSON")
        return when (source[index]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> literal("true", true)
            'f' -> literal("false", false)
            'n' -> literal("null", null)
            else -> parseNumber()
        }
    }

    private fun parseObject(): Map<String, Any?> {
        expect('{')
        val out = linkedMapOf<String, Any?>()
        skipWs()
        if (peek('}')) return out
        while (true) {
            skipWs()
            val key = parseString()
            skipWs()
            expect(':')
            out[key] = parseValue()
            skipWs()
            when {
                peek(',') -> continue
                peek('}') -> return out
                else -> error("Expected ',' or '}' in JSON object")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        val out = mutableListOf<Any?>()
        skipWs()
        if (peek(']')) return out
        while (true) {
            out += parseValue()
            skipWs()
            when {
                peek(',') -> continue
                peek(']') -> return out
                else -> error("Expected ',' or ']' in JSON array")
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val out = StringBuilder()
        while (index < source.length) {
            val ch = source[index++]
            when (ch) {
                '"' -> return out.toString()
                '\\' -> out.append(escape())
                else -> out.append(ch)
            }
        }
        error("Unterminated JSON string")
    }

    private fun escape(): Char {
        if (index >= source.length) error("Unterminated JSON escape")
        return when (val ch = source[index++]) {
            '"', '\\', '/' -> ch
            'b' -> '\b'
            'f' -> '\u000C'
            'n' -> '\n'
            'r' -> '\r'
            't' -> '\t'
            'u' -> unicode()
            else -> error("Unknown JSON escape")
        }
    }

    private fun unicode(): Char {
        if (index + 4 > source.length) error("Short JSON unicode escape")
        val hex = source.substring(index, index + 4)
        index += 4
        return hex.toInt(16).toChar()
    }

    private fun parseNumber(): Number {
        val start = index
        if (source[index] == '-') index++
        while (index < source.length && source[index].isDigit()) index++
        val floating = index < source.length && source[index] in ".eE"
        if (floating) {
            while (index < source.length && source[index] in "+-.eE0123456789") index++
            return source.substring(start, index).toDouble()
        }
        return source.substring(start, index).toLong()
    }

    private fun literal(token: String, value: Any?): Any? {
        if (!source.startsWith(token, index)) error("Expected $token")
        index += token.length
        return value
    }

    private fun expect(ch: Char) {
        skipWs()
        if (index >= source.length || source[index] != ch) error("Expected '$ch'")
        index++
    }

    private fun peek(ch: Char): Boolean {
        if (index >= source.length || source[index] != ch) return false
        index++
        return true
    }
}
