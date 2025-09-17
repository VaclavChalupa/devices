package cz.chalupa.test.devices.api.auth

import cz.chalupa.test.devices.api.auth.BasicAuthConfiguration.BasicAuthProperties
import cz.chalupa.test.devices.api.client.ClientService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.web.filter.OncePerRequestFilter
import java.nio.charset.StandardCharsets
import java.util.Base64

@Configuration
@EnableConfigurationProperties(BasicAuthProperties::class)
class BasicAuthConfiguration {

    @ConfigurationProperties("app.auth.basic")
    data class BasicAuthProperties(val username: String, val password: String) {

        fun valid(username: String, password: String) = this.username == username && this.password == password
    }
}

class DummyBasicAuthFilter(
    private val basicAuthProperties: BasicAuthProperties,
    private val authContext: AuthContext,
    private val clientService: ClientService,
) : OncePerRequestFilter() {

    companion object {
        private val log: Logger = LoggerFactory.getLogger(OncePerRequestFilter::class.java)

        private const val AUTHORIZATION_HEADER = "Authorization"
        private const val BASIC_PREFIX = "Basic "

        const val ORDER = 5
    }

    public override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        try {
            val basicAuthHeader = request.getHeader(AUTHORIZATION_HEADER)?.takeIf { it.startsWith(BASIC_PREFIX) } ?: return response.unauthorized()

            val (name, password) = runCatching {
                String(Base64.getDecoder().decode(basicAuthHeader.removePrefix(BASIC_PREFIX)), StandardCharsets.UTF_8).split(":", limit = 2)
            }.getOrNull()?.takeIf { it.size == 2 } ?: return response.unauthorized()

            if (!basicAuthProperties.valid(name, password)) {
                return response.unauthorized()
            }

            val clientId = clientService.findClientId(name) ?: return response.unauthorized()

            authContext.client = AuthenticatedClient(clientId)
            log.info("action=setAuthContext user=${authContext.client}")
            return filterChain.doFilter(request, response)
        } finally {
            authContext.clear()
        }
    }

    private fun HttpServletResponse.unauthorized() {
        log.info("action=authentication status=error")
        setHeader("WWW-Authenticate", """Basic realm="Access to the app"""")
        sendError(HttpStatus.UNAUTHORIZED.value(), HttpStatus.UNAUTHORIZED.reasonPhrase)
    }
}
