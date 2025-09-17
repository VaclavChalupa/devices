package cz.chalupa.test.devices.api.auth
import cz.chalupa.test.devices.api.auth.BasicAuthConfiguration.BasicAuthProperties
import cz.chalupa.test.devices.api.client.ClientId
import cz.chalupa.test.devices.api.client.ClientService
import io.kotest.core.spec.style.FunSpec
import io.mockk.clearAllMocks
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import java.nio.charset.StandardCharsets
import java.util.Base64

class DummyBasicAuthFilterTest : FunSpec({

    val basicAuthProperties: BasicAuthProperties = mockk()
    val authContext: AuthContext = mockk(relaxed = true)
    val clientService: ClientService = mockk()

    val request: HttpServletRequest = mockk()
    val response: HttpServletResponse = mockk(relaxed = true)
    val filterChain: FilterChain = mockk(relaxed = true)

    val filter = DummyBasicAuthFilter(basicAuthProperties, authContext, clientService)

    beforeAny {
        clearAllMocks()
    }

    test("should return 401 when no Authorization header") {
        every { request.getHeader("Authorization") } returns null

        filter.doFilterInternal(request, response, filterChain)

        verify { response.setHeader("WWW-Authenticate", """Basic realm="Access to the app"""") }
        verify { response.sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.reasonPhrase) }
        confirmVerified(filterChain)
    }

    test("should return 401 when Authorization header is not Basic") {
        every { request.getHeader("Authorization") } returns "Bearer token"

        filter.doFilterInternal(request, response, filterChain)

        verify { response.sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.reasonPhrase) }
        confirmVerified(filterChain)
    }

    test("should return 401 when invalid base64") {
        every { request.getHeader("Authorization") } returns "Basic notBase:64"

        filter.doFilterInternal(request, response, filterChain)

        verify { response.sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.reasonPhrase) }
        confirmVerified(filterChain)
    }

    test("should return 401 when invalid credential format") {
        val invalid = Base64.getEncoder().encodeToString("user-pass".toByteArray())
        every { request.getHeader("Authorization") } returns "Basic $invalid"

        filter.doFilterInternal(request, response, filterChain)

        verify { response.sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.reasonPhrase) }
        confirmVerified(filterChain)
    }

    test("should return 401 when credentials are not not valid") {
        val credentials = Base64.getEncoder().encodeToString("user:pass".toByteArray())
        every { request.getHeader("Authorization") } returns "Basic $credentials"
        every { basicAuthProperties.valid(any(), any()) } returns false

        filter.doFilterInternal(request, response, filterChain)

        verify { response.sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.reasonPhrase) }
        confirmVerified(filterChain)
    }

    test("should return 401 when no client found by provided name") {
        val credentials = Base64.getEncoder().encodeToString("user:pass".toByteArray())
        every { request.getHeader("Authorization") } returns "Basic $credentials"
        every { basicAuthProperties.valid("user", "pass") } returns true
        every { clientService.findClientId("user") } returns null

        filter.doFilterInternal(request, response, filterChain)

        verify { response.sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.reasonPhrase) }
        confirmVerified(filterChain)
    }

    test("should authenticate and call filterChain on valid credentials") {
        val credentials = Base64.getEncoder().encodeToString("user:pass".toByteArray(StandardCharsets.UTF_8))
        val clientId = ClientId()

        every { request.getHeader("Authorization") } returns "Basic $credentials"
        every { basicAuthProperties.valid("user", "pass") } returns true
        every { clientService.findClientId("user") } returns clientId

        filter.doFilterInternal(request, response, filterChain)

        verify { authContext.client = match { it.clientId == clientId } }
        verify { filterChain.doFilter(request, response) }
        verify { authContext.clear() }
    }
})
