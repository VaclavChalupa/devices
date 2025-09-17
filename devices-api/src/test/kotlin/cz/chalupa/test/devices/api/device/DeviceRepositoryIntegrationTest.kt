package cz.chalupa.test.devices.api.device

import cz.chalupa.test.devices.api.SpringIntegrationTest
import cz.chalupa.test.devices.api.TestRepositoryFactory
import cz.chalupa.test.devices.api.client
import cz.chalupa.test.devices.api.device
import cz.chalupa.test.devices.api.faker
import cz.chalupa.test.devices.db.enums.DeviceType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.DuplicateKeyException

class DeviceRepositoryIntegrationTest(
    private val repository: DeviceRepository,
    private val repositoryFactory: TestRepositoryFactory,
) : SpringIntegrationTest({

    val client = client()

    beforeAny {
        repositoryFactory.createClient(client)
    }

    test("should get all devices ordered by device type (Gateway > Switch > Access Point)") {
        val deviceA = repositoryFactory.createDevice(device(registeredBy = client.id, deviceType = DeviceType.ACCESS_POINT))
        val deviceB = repositoryFactory.createDevice(device(registeredBy = client.id, deviceType = DeviceType.SWITCH))
        val deviceC = repositoryFactory.createDevice(device(registeredBy = client.id, deviceType = DeviceType.GATEWAY))

        repository.getAllDevices() shouldHaveSize 3 shouldContainInOrder listOf(deviceC, deviceB, deviceA)
    }

    test("should get device by mac address") {
        val device = repositoryFactory.createDevice(device(registeredBy = client.id, deviceType = DeviceType.ACCESS_POINT))

        repository.getDeviceByMacAddress(device.macAddress) shouldBe device
        repository.getDeviceByMacAddress(faker.internet.macAddress()) shouldBe null
    }

    test("should create device") {
        val root = device(registeredBy = client.id, deviceType = DeviceType.GATEWAY)
        repository.createDevice(root) shouldBe root should {
            it.uplinkMacAddress shouldBe null
            it.uplinkDeviceId shouldBe null
        }

        val child = device(registeredBy = client.id, deviceType = DeviceType.SWITCH, uplinkMacAddress = root.macAddress, uplinkDeviceId = root.id)
        repository.createDevice(child) shouldBe child should {
            it.uplinkMacAddress shouldBe root.macAddress
            it.uplinkDeviceId shouldBe root.id
        }

        shouldThrow<DuplicateKeyException> {
            repository.createDevice(child)
        }
        shouldThrow<DataIntegrityViolationException> {
            repository.createDevice(device(registeredBy = client.id, uplinkMacAddress = faker.internet.macAddress(), uplinkDeviceId = DeviceId()))
        }

        repository.getAllDevices() shouldHaveSize 2 shouldContainInOrder listOf(root, child)
    }

    test("should get device tree by mac address") {
        val deviceA = repositoryFactory.createDevice(
            device(deviceType = DeviceType.GATEWAY, registeredBy = client.id)
        )
        val deviceAA = repositoryFactory.createDevice(
            device(deviceType = DeviceType.SWITCH, registeredBy = client.id, uplinkMacAddress = deviceA.macAddress, uplinkDeviceId = deviceA.id)
        )
        val deviceAAA = repositoryFactory.createDevice(
            device(deviceType = DeviceType.ACCESS_POINT, registeredBy = client.id, uplinkMacAddress = deviceAA.macAddress, uplinkDeviceId = deviceAA.id)
        )
        val deviceAAB = repositoryFactory.createDevice(
            device(deviceType = DeviceType.ACCESS_POINT, registeredBy = client.id, uplinkMacAddress = deviceAA.macAddress, uplinkDeviceId = deviceAA.id)
        )
        val deviceAB = repositoryFactory.createDevice(
            device(deviceType = DeviceType.SWITCH, registeredBy = client.id, uplinkMacAddress = deviceA.macAddress, uplinkDeviceId = deviceA.id)
        )

        val deviceB = repositoryFactory.createDevice(device(deviceType = DeviceType.GATEWAY, registeredBy = client.id))

        repository.getDevicesTree(deviceA.macAddress) shouldContainExactlyInAnyOrder listOf(deviceA, deviceAA, deviceAB, deviceAAA, deviceAAB)
        repository.getDevicesTree(deviceAA.macAddress) shouldContainExactlyInAnyOrder listOf(deviceAA, deviceAAA, deviceAAB)
        repository.getDevicesTree(deviceB.macAddress) shouldContainExactlyInAnyOrder listOf(deviceB)
        repository.getDevicesTree(faker.internet.macAddress()).shouldBeEmpty()
    }

})
