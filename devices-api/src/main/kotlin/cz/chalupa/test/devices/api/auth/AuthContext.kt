package cz.chalupa.test.devices.api.auth

import org.slf4j.MDC

open class AuthContext {

    companion object {
        private const val USER_ID_CONTEXT = "clientId"

        fun putUserToMDC(client: AuthenticatedClient) {
            MDC.put(USER_ID_CONTEXT, "${client.clientId}")
        }

        fun removeUserFromMDC() {
            MDC.remove(USER_ID_CONTEXT)
        }
    }

    open var authClient: AuthenticatedClient? = null
        set(value) {
            field = value
            if (value != null) putUserToMDC(value) else removeUserFromMDC()
        }

    open fun clear() {
        this.authClient = null
    }
}

var AuthContext.client: AuthenticatedClient
    get() = authClient!!
    set(value) {
        authClient = value
    }
