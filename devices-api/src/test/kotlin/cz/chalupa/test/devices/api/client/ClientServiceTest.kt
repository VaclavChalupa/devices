package cz.chalupa.test.devices.api.client

import cz.chalupa.test.devices.api.client
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk

class ClientServiceTest : FunSpec({

    val repository: ClientRepository = mockk()

    val service = ClientService(repository)

    beforeAny {
        clearAllMocks()
    }

    test("should return client found by repository") {
        val client = client()
        every { repository.getClient(client.name) } returns client
        every { repository.getClient("unknown") } returns null

        service.findClientId(client.name) shouldBe client.id
        service.findClientId("unknown") shouldBe null
    }
})
