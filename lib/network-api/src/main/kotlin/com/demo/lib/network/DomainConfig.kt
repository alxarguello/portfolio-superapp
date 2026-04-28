package com.demo.lib.network

/**
 * Configuration for per-vertical domain resolution.
 *
 * Each vertical can be routed to a different backend domain, enabling
 * independent scaling and deployment of vertical services. The network
 * client resolves the target domain by matching the request path or
 * an explicit [VerticalDomain] parameter.
 *
 * @property scheme URL scheme, typically "https".
 * @property domains Map of verticals to their backend base URLs.
 * @property fallbackDomain Base URL used when no vertical match is found.
 */
data class DomainConfig(
    val scheme: String = "https",
    val domains: Map<VerticalDomain, String>,
    val fallbackDomain: String,
) {
    /**
     * Backend domain identifiers for request routing.
     *
     * Each vertical maps to a dedicated backend service. [AUTH] and
     * [OBSERVABILITY] handle cross-cutting concerns shared by all verticals.
     */
    enum class VerticalDomain {
        SENDMONEY,
        PAYMENT,
        SHOP,
        CONTACTS,
        TRADING,
        AUTH,
        OBSERVABILITY,
    }
}
