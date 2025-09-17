package cz.chalupa.test.devices.api.client

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class ClientService(
    private val repository: ClientRepository,
) {

    companion object {
        private val log: Logger = LoggerFactory.getLogger(ClientService::class.java)
    }

    fun findClientId(name: String): ClientId? {
        log.info("action=findClientId status=start name=$name")
        val client = repository.getClient(name)
        log.info("action=findClientId status=end name=$name clientId=${client?.id}")
        return client?.id
    }
}
