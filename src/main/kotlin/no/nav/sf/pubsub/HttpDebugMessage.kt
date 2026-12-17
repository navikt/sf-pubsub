package no.nav.sf.pubsub

import org.http4k.core.HttpMessage

private val debugHeaders = setOf("accept", "content-type", "content-length", "content-encoding", "retry-after")

internal fun HttpMessage.toDebugMessage(): String =
    replaceHeaders(headers.filter { (name, _) -> name.lowercase() in debugHeaders }).toMessage()
