package com.quadro.vpn.data.model

enum class AppThemeMode(val title: String) {
    OBSIDIAN_GOLD("Obsidian Gold"),
    GREEN("Зелёная"),
    DARK("Тёмная"),
    LIGHT("Светлая")
}

enum class PingProtocol(val title: String) {
    QUADRO_PING("Quadro Ping"),
    TCP_CONNECT("TCP Connect"),
    HTTP_GET("HTTP GET"),
    HTTP_HEAD("HTTP HEAD"),
    ICMP("ICMP Ping")
}

enum class PingDisplayMode(val title: String) {
    MS("Цифры (мс)"),
    BAR("Шкала"),
    BOTH("Шкала и цифры"),
    DOTS("Точки")
}

enum class ServerSortMode(val title: String) {
    DEFAULT("По умолчанию"),
    PING("По пингу"),
    NAME("По имени")
}

enum class ConnectStyle(val title: String) {
    CLASSIC("Классический"),
    COMPACT("Компактный")
}

enum class TunnelMode(val title: String) {
    TUN_AND_PROXY("TUN + Proxy"),
    TUN_ONLY("Только TUN"),
    PROXY_ONLY("Только Proxy")
}

data class ServerNode(
    val id: String,
    val providerId: String,
    val name: String,
    val flag: String = "🌐",
    val protocol: String,      // VLESS, Hysteria2, VMess, Trojan, SS, WG
    val transport: String = "", // XHTTP, TCP, WS, gRPC
    val security: String = "",  // REALITY, TLS
    val rawUrl: String,
    val pingMs: Int? = null,
    val tag: String = ""        // например "Белый список"
)

data class Provider(
    val id: String,
    val name: String,
    val subscriptionUrl: String,
    val supportUrl: String = "",
    val siteUrl: String = "",
    val description: String = "",
    val remainingDays: Int = 0,
    val usedTrafficGb: Float = 0f,
    val totalTrafficGb: Float = 0f, // 0 = безлимит
    val showOnHome: Boolean = true,
    val customIntervalHours: Int? = null,
    val customPingDisplay: PingDisplayMode? = null,
    val customPingProtocol: PingProtocol? = null,
    val customPingUrl: String? = null,
    val customSort: ServerSortMode? = null,
    val customConnectStyle: ConnectStyle? = null,
    val customDns: String = "",
    val updatedAt: String = ""
)

data class AppSettings(
    // Оформление
    val themeMode: AppThemeMode = AppThemeMode.OBSIDIAN_GOLD,
    val amoledBlack: Boolean = false,
    val materialYou: Boolean = false,
    val textScale: Float = 1.0f,
    val language: String = "Auto",
    val vibrationEnabled: Boolean = true,
    val connectStyle: ConnectStyle = ConnectStyle.CLASSIC,

    // Прокси по приложениям
    val perAppProxyEnabled: Boolean = false,
    val perAppBypassMode: Boolean = true, // true = Обход, false = Только через туннель
    val selectedPackages: Set<String> = emptySet(),
    val hideSystemApps: Boolean = true,

    // Соединение
    val autoConnect: Boolean = false,
    val autoConnectOnBoot: Boolean = false,
    val killSwitch: Boolean = false,
    val allowLan: Boolean = true,
    val hotspotEnabled: Boolean = false,
    val lanViaProxy: Boolean = false,

    // Туннель
    val tunnelMode: TunnelMode = TunnelMode.TUN_AND_PROXY,
    val useXrayTunBeta: Boolean = false,
    val routingProfilesEnabled: Boolean = true,
    val showSpeedInNotification: Boolean = false,
    val keepAwake: Boolean = false,
    val fragmentation: Boolean = false,
    val muxEnabled: Boolean = false,
    val ipType: String = "Авто",
    val dnsServers: String = "Cloudflare + Google",
    val mtu: String = "Авто",
    val memoryLimitMb: Int = 100,
    val removeMemoryLimit: Boolean = false,
    val proxyOnlyHideIcon: Boolean = false,
    val socksAuthEnabled: Boolean = true,
    val socksLogin: String = "quadro_user",
    val socksPassword: String = "q9x2k7p4",
    val socksPort: Int = 10808,
    val httpAuthEnabled: Boolean = true,
    val httpPort: Int = 10809,
    val blockUdp: Boolean = false,
    val routeOnly: Boolean = true,

    // Провайдеры и пинг
    val autoUpdateProviders: Boolean = true,
    val updateIntervalHours: Int = 2,
    val notifyOnUpdate: Boolean = false,
    val updateOnLaunch: Boolean = true,
    val pingOnLaunch: Boolean = false,
    val pingOnUpdate: Boolean = false,
    val sendHwid: Boolean = true,
    val userAgent: String = "Quadro/1.0.0/android",
    val sortMode: ServerSortMode = ServerSortMode.DEFAULT,
    val pingProtocol: PingProtocol = PingProtocol.QUADRO_PING,
    val pingDisplay: PingDisplayMode = PingDisplayMode.MS,
    val pingUrl: String = "https://www.gstatic.com/generate_204",
    val pingTimeoutSec: Int = 3,

    // Производительность и отладка
    val disconnectOnLock: Boolean = false,
    val showMemoryMonitor: Boolean = false,
    val sniffingEnabled: Boolean = true,
    val idleTimeoutSec: Int = 300,
    val maxTcpConnections: Int = 256,
    val maxUdpConnections: Int = 128,
    val logRetention: String = "1 час",
    val logLevel: String = "Выключены"
)
