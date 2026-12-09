package com.example.core

import com.example.domain.model.ProxyType
import java.net.URLEncoder

object ProxyConfigValidator {

    private val validHostRegex = Regex("""^[a-zA-Z0-9.\-:\[\]]{1,253}$""")

    sealed class ValidationResult {
        data class Valid(val proxyUri: String?) : ValidationResult()
        data class Invalid(val reason: String) : ValidationResult()
    }

    fun validateAndBuildUri(
        type: ProxyType,
        host: String,
        port: Int,
        username: String = "",
        password: String = ""
    ): ValidationResult {
        if (type == ProxyType.NONE) return ValidationResult.Valid(null)

        val trimmedHost = host.trim()
        if (trimmedHost.isEmpty()) {
            return ValidationResult.Invalid("Proxy host cannot be empty")
        }
        if (!validHostRegex.matches(trimmedHost) || trimmedHost.any { it.isISOControl() || it.isWhitespace() }) {
            return ValidationResult.Invalid("Proxy host contains invalid characters")
        }
        if (port !in 1..65535) {
            return ValidationResult.Invalid("Proxy port must be between 1 and 65535")
        }

        val scheme = type.scheme ?: return ValidationResult.Valid(null)
        val trimmedUser = username.trim()
        val authPrefix = if (trimmedUser.isNotEmpty()) {
            val encodedUser = URLEncoder.encode(trimmedUser, Charsets.UTF_8.name())
            val encodedPass = URLEncoder.encode(password, Charsets.UTF_8.name())
            "$encodedUser:$encodedPass@"
        } else {
            ""
        }

        val normalizedHost = if (trimmedHost.contains(':') && !trimmedHost.startsWith('[')) {
            "[$trimmedHost]"
        } else {
            trimmedHost
        }

        return ValidationResult.Valid("$scheme://$authPrefix$normalizedHost:$port")
    }
}
