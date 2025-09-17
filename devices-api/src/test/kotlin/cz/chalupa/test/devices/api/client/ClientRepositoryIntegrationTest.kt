package cz.chalupa.test.devices.api.client

import cz.chalupa.test.devices.api.SpringIntegrationTest
import cz.chalupa.test.devices.api.TestRepositoryFactory
import cz.chalupa.test.devices.api.client
import io.kotest.matchers.shouldBe

class ClientRepositoryIntegrationTest(
    private val repository: ClientRepository,
    private val repositoryFactory: TestRepositoryFactory,
) : SpringIntegrationTest({

    test("should get client by name") {
        val clientA = repositoryFactory.createClient(client(name = "A"))
        val clientB = repositoryFactory.createClient(client(name = "B"))

        repository.getClient("A") shouldBe clientA
        repository.getClient("B") shouldBe clientB
        repository.getClient("C") shouldBe null
    }
})
