package no.nav.sf.pubsub

import org.http4k.core.Method
import org.http4k.core.Request
import org.http4k.core.Response
import org.http4k.core.Status
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HttpDebugMessageTest {
    @Test
    fun `request dump keeps the body and omits credential headers without changing the request`() {
        val expected =
            Request(Method.POST, "/etasks")
                .header("Content-Type", "application/json")
                .body("""{"task":"example"}""")
        val request =
            expected
                .header("Authorization", "Bearer example-token")
                .header("aUtHoRiZaTiOn", "Bearer another-example-token")
                .header("Cookie", "session=example-session")
                .header("X-Custom-Api-Key", "example-key")

        assertEquals(expected.toMessage(), request.toDebugMessage())
        assertEquals("Bearer example-token", request.header("Authorization"))
        assertEquals("example-key", request.header("X-Custom-Api-Key"))
    }

    @Test
    fun `response dump keeps the body and omits cookies and custom token headers`() {
        val expected =
            Response(Status.TOO_MANY_REQUESTS)
                .header("rEtRy-AfTeR", "10")
                .body("""{"error":"retry later"}""")
        val response =
            expected
                .header("sEt-CoOkIe", "session=example-session")
                .header("X-Access-Token", "example-token")

        assertEquals(expected.toMessage(), response.toDebugMessage())
        assertEquals("example-token", response.header("X-Access-Token"))
    }
}
