package com.quadro.vpn.core.parser

import android.net.Uri
import android.util.Base64
import com.quadro.vpn.data.model.ServerNode
import java.net.URLDecoder
import java.util.UUID

object LinkParser {

    fun parseSingle(raw: String, providerId: String = "manual"): ServerNode? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        return when {
            trimmed.startsWith("vless://", ignoreCase = true) -> parseVless(trimmed, providerId)
            trimmed.startsWith("hysteria2://", ignoreCase = true) ||
                trimmed.startsWith("hy2://", ignoreCase = true) -> parseHysteria2(trimmed, providerId)
            trimmed.startsWith("trojan://", ignoreCase = true) -> parseGeneric(trimmed, "Trojan", providerId)
            trimmed.startsWith("vmess://", ignoreCase = true) -> parseGeneric(trimmed, "VMess", providerId)
            trimmed.startsWith("ss://", ignoreCase = true) -> parseGeneric(trimmed, "Shadowsocks", providerId)
            trimmed.startsWith("wg://", ignoreCase = true) -> parseGeneric(trimmed, "WireGuard", providerId)
            else -> null
        }
    }

    fun parseSubscriptionBody(body: String, providerId: String): List<ServerNode> {
        val decoded = try {
            val clean = body.replace("\n", "").replace("\r", "").trim()
            if (clean.contains("://")) clean
            else String(Base64.decode(clean, Base64.DEFAULT))
        } catch (_: Exception) {
            body
        }

        return decoded.lines()
            .mapNotNull { parseSingle(it, providerId) }
    }

    private fun parseVless(url: String, providerId: String): ServerNode {
        val uri = Uri.parse(url)
        val name = extractFragmentName(url, "VLESS Server")
        val type = uri.getQueryParameter("type")?.uppercase() ?: "TCP"
        val security = uri.getQueryParameter("security")?.uppercase() ?: "REALITY"
        return ServerNode(
            id = UUID.randomUUID().toString(),
            providerId = providerId,
            name = name,
            flag = guessFlag(name),
            protocol = "VLESS",
            transport = type,
            security = security,
            rawUrl = url
        )
    }

    private fun parseHysteria2(url: String, providerId: String): ServerNode {
        val name = extractFragmentName(url, "Hysteria2 Server")
        return ServerNode(
            id = UUID.randomUUID().toString(),
            providerId = providerId,
            name = name,
            flag = guessFlag(name),
            protocol = "Hysteria2",
            transport = "QUIC",
            security = "TLS",
            rawUrl = url
        )
    }

    private fun parseGeneric(url: String, protocol: String, providerId: String): ServerNode {
        val name = extractFragmentName(url, "$protocol Server")
        return ServerNode(
            id = UUID.randomUUID().toString(),
            providerId = providerId,
            name = name,
            flag = guessFlag(name),
            protocol = protocol,
            rawUrl = url
        )
    }

    private fun extractFragmentName(url: String, fallback: String): String {
        val idx = url.indexOf('#')
        if (idx == -1 || idx + 1 >= url.length) return fallback
        return try {
            URLDecoder.decode(url.substring(idx + 1), "UTF-8").trim().ifEmpty { fallback }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun guessFlag(name: String): String {
        val n = name.lowercase()
        return when {
            n.contains("germany") || n.contains("de ") || n.contains("герман") -> "🇩🇪"
            n.contains("netherlands") || n.contains("nl ") || n.contains("нидерланд") -> "🇳🇱"
            n.contains("poland") || n.contains("pl ") || n.contains("польш") -> "🇵🇱"
            n.contains("france") || n.contains("fr ") || n.contains("франц") -> "🇫🇷"
            n.contains("finland") || n.contains("fi ") || n.contains("финлянд") -> "🇫🇮"
            n.contains("usa") || n.contains("us ") || n.contains("сша") -> "🇺🇸"
            n.contains("uk") || n.contains("gb ") || n.contains("лондон") -> "🇬🇧"
            else -> "🌐"
        }
    }
}
