package com.taha.azanquran.domain.quran

/**
 * Lightweight, strict RFC-8259 JSON parser and encoder implemented in pure Kotlin so
 * Tafsir API response verification, verified local bundles, and verified v2 disk cache
 * behave identically on Android devices and pure JVM unit tests.
 */
internal object TafsirJsonCodec {

  fun parseObject(input: String): Map<String, Any?>? {
    val parser = Parser(input)
    val value = runCatching { parser.parseRoot() }.getOrNull() ?: return null
    @Suppress("UNCHECKED_CAST")
    return value as? Map<String, Any?>
  }

  fun parseArray(input: String): List<Any?>? {
    val parser = Parser(input)
    val value = runCatching { parser.parseRoot() }.getOrNull() ?: return null
    @Suppress("UNCHECKED_CAST")
    return value as? List<Any?>
  }

  fun encodeObject(fields: Map<String, Any?>): String = buildString {
    append('{')
    var first = true
    for ((key, value) in fields) {
      if (!first) append(',')
      first = false
      appendQuoted(key)
      append(':')
      appendValue(value)
    }
    append('}')
  }

  private fun StringBuilder.appendValue(value: Any?) {
    when (value) {
      null -> append("null")
      is Boolean -> append(if (value) "true" else "false")
      is Number -> append(value.toString())
      is String -> appendQuoted(value)
      is Map<*, *> -> {
        append('{')
        var first = true
        for ((k, v) in value) {
          if (k is String) {
            if (!first) append(',')
            first = false
            appendQuoted(k)
            append(':')
            appendValue(v)
          }
        }
        append('}')
      }
      is List<*> -> {
        append('[')
        value.forEachIndexed { idx, item ->
          if (idx > 0) append(',')
          appendValue(item)
        }
        append(']')
      }
      else -> appendQuoted(value.toString())
    }
  }

  private fun StringBuilder.appendQuoted(str: String) {
    append('"')
    for (ch in str) {
      when (ch) {
        '"' -> append("\\\"")
        '\\' -> append("\\\\")
        '\b' -> append("\\b")
        '\u000C' -> append("\\f")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> if (ch.code < 0x20) {
          append(String.format("\\u%04x", ch.code))
        } else {
          append(ch)
        }
      }
    }
    append('"')
  }

  private class Parser(private val src: String) {
    private var pos: Int = 0

    fun parseRoot(): Any? {
      skipWhitespace()
      val v = parseValue()
      skipWhitespace()
      if (pos != src.length) throw IllegalArgumentException("Trailing characters at $pos")
      return v
    }

    private fun parseValue(): Any? {
      skipWhitespace()
      if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
      return when (val ch = src[pos]) {
        '{' -> parseObjectInternal()
        '[' -> parseArrayInternal()
        '"' -> parseStringInternal()
        't' -> parseLiteral("true", true)
        'f' -> parseLiteral("false", false)
        'n' -> parseLiteral("null", null)
        '-', in '0'..'9' -> parseNumberInternal()
        else -> throw IllegalArgumentException("Unexpected character '$ch' at $pos")
      }
    }

    private fun parseObjectInternal(): Map<String, Any?> {
      expect('{')
      skipWhitespace()
      val map = LinkedHashMap<String, Any?>()
      if (peek() == '}') {
        pos++
        return map
      }
      while (true) {
        skipWhitespace()
        val key = parseStringInternal()
        skipWhitespace()
        expect(':')
        val value = parseValue()
        map[key] = value
        skipWhitespace()
        when (peek()) {
          ',' -> pos++
          '}' -> {
            pos++
            return map
          }
          else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
        }
      }
    }

    private fun parseArrayInternal(): List<Any?> {
      expect('[')
      skipWhitespace()
      val list = ArrayList<Any?>()
      if (peek() == ']') {
        pos++
        return list
      }
      while (true) {
        list.add(parseValue())
        skipWhitespace()
        when (peek()) {
          ',' -> pos++
          ']' -> {
            pos++
            return list
          }
          else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
        }
      }
    }

    private fun parseStringInternal(): String {
      expect('"')
      val sb = StringBuilder()
      while (pos < src.length) {
        val ch = src[pos++]
        when (ch) {
          '"' -> return sb.toString()
          '\\' -> {
            if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
            when (val esc = src[pos++]) {
              '"' -> sb.append('"')
              '\\' -> sb.append('\\')
              '/' -> sb.append('/')
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                val hex = src.substring(pos, pos + 4)
                pos += 4
                sb.append(hex.toInt(16).toChar())
              }
              else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
            }
          }
          else -> sb.append(ch)
        }
      }
      throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNumberInternal(): Number {
      val start = pos
      if (peek() == '-') pos++
      while (pos < src.length && src[pos] in '0'..'9') pos++
      var isFloat = false
      if (pos < src.length && src[pos] == '.') {
        isFloat = true
        pos++
        while (pos < src.length && src[pos] in '0'..'9') pos++
      }
      if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
        isFloat = true
        pos++
        if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
        while (pos < src.length && src[pos] in '0'..'9') pos++
      }
      val raw = src.substring(start, pos)
      return if (isFloat) raw.toDouble() else raw.toLong()
    }

    private fun <T> parseLiteral(expected: String, result: T): T {
      if (!src.startsWith(expected, pos)) {
        throw IllegalArgumentException("Expected '$expected' at $pos")
      }
      pos += expected.length
      return result
    }

    private fun skipWhitespace() {
      while (pos < src.length && src[pos] in charArrayOf(' ', '\t', '\n', '\r')) {
        pos++
      }
    }

    private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'

    private fun expect(ch: Char) {
      if (pos >= src.length || src[pos] != ch) {
        throw IllegalArgumentException("Expected '$ch' at $pos")
      }
      pos++
    }
  }
}

internal fun Map<String, Any?>.stringField(key: String): String? = this[key] as? String

internal fun Map<String, Any?>.intField(key: String): Int? = (this[key] as? Number)?.toInt()

internal fun Map<String, Any?>.booleanField(key: String): Boolean? = this[key] as? Boolean

@Suppress("UNCHECKED_CAST")
internal fun Map<String, Any?>.objectField(key: String): Map<String, Any?>? = this[key] as? Map<String, Any?>

@Suppress("UNCHECKED_CAST")
internal fun Map<String, Any?>.listField(key: String): List<Any?>? = this[key] as? List<Any?>
