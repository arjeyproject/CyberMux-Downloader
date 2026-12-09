package com.example.core

/**
 * Safely tokenizes power-user yt-dlp CLI arguments into argv pairs without shell execution,
 * blocking flags that could execute arbitrary commands or escape sandboxed output directories.
 */
object CliArgsSanitizer {

    private val blockedFlags = setOf(
        "--exec",
        "--exec-before-download",
        "--config-location",
        "--config-locations",
        "--batch-file",
        "-a",
        "--paths",
        "-p",
        "-o",
        "--output",
        "--cookies",
        "--cookies-from-browser",
        "--update",
        "-u"
    )

    data class SanitizedArgs(
        val options: List<Pair<String, String?>>,
        val skippedFlags: List<String>
    )

    fun parseAndSanitize(rawInput: String): SanitizedArgs {
        if (rawInput.isBlank()) return SanitizedArgs(emptyList(), emptyList())

        val tokens = tokenize(rawInput)
        val options = mutableListOf<Pair<String, String?>>()
        val skipped = mutableListOf<String>()

        var index = 0
        while (index < tokens.size) {
            val token = tokens[index]
            if (!token.startsWith("-")) {
                skipped.add(token)
                index++
                continue
            }

            val normalizedFlag = token.substringBefore('=').lowercase()
            if (normalizedFlag in blockedFlags) {
                skipped.add(token)
                // If value was passed as the next separate token, skip it too
                if (!token.contains('=') && index + 1 < tokens.size && !tokens[index + 1].startsWith("-")) {
                    index += 2
                } else {
                    index++
                }
                continue
            }

            if (token.contains('=')) {
                val key = token.substringBefore('=')
                val value = token.substringAfter('=')
                options.add(key to value)
                index++
            } else if (index + 1 < tokens.size && !tokens[index + 1].startsWith("-")) {
                options.add(token to tokens[index + 1])
                index += 2
            } else {
                options.add(token to null)
                index++
            }
        }

        return SanitizedArgs(options, skipped)
    }

    internal fun tokenize(input: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var quoteChar: Char? = null
        var escaping = false

        for (ch in input) {
            when {
                escaping -> {
                    current.append(ch)
                    escaping = false
                }
                ch == '\\' && quoteChar != '\'' -> {
                    escaping = true
                }
                quoteChar != null -> {
                    if (ch == quoteChar) {
                        quoteChar = null
                    } else {
                        current.append(ch)
                    }
                }
                ch == '"' || ch == '\'' -> {
                    quoteChar = ch
                }
                ch.isWhitespace() -> {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) {
            result.add(current.toString())
        }
        return result
    }
}
