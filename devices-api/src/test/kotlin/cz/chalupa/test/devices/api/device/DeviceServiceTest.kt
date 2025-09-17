package cz.chalupa.test.devices.api.device

import cz.chalupa.test.devices.api.auth.AuthContext
import cz.chalupa.test.devices.api.auth.AuthenticatedClient
import cz.chalupa.test.devices.api.client.ClientId
import cz.chalupa.test.devices.api.device
import cz.chalupa.test.devices.api.faker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class DeviceServiceTest : FunSpec({

    val clientId = ClientId()
    val authenticatedClient = AuthenticatedClient(clientId = clientId)
    val authContext: AuthContext = mockk { every { authClient } returns authenticatedClient }
    val repository: DeviceRepository = mockk()

    val service = DeviceService(authContext, repository)

    beforeAny {
        clearMocks(repository)
    }

    test("should get all devices") {
        val devices = listOf(device(registeredBy = clientId), device(registeredBy = clientId), device(registeredBy = clientId))
        every { repository.getAllDevices() } returns devices

        service.getAllDevices() shouldHaveSize 3 shouldBe devices
    }

    context("should get device by mac address") {

        val macAddress = faker.internet.macAddress()

        test("should get the device if found") {
            val device = device(registeredBy = clientId, macAddress = macAddress)
            every { repository.getDeviceByMacAddress(macAddress) } returns device

            service.getDevice(macAddress) shouldBe device
        }

        test("should get null if not found") {
            every { repository.getDeviceByMacAddress(macAddress) } returns null
            service.getDevice(macAddress) shouldBe null
        }
    }

    context("should get devices from a specified device") {

        val macAddress = faker.internet.macAddress()

        test("should get the device and descendant") {
            val device = device(registeredBy = clientId, macAddress = macAddress)
            val descendants = listOf(
                device(registeredBy = clientId, uplinkMacAddress = macAddress, uplinkDeviceId = device.id),
                device(registeredBy = clientId, uplinkMacAddress = macAddress, uplinkDeviceId = device.id),
            )
            every { repository.getDeviceByMacAddress(macAddress) } returns device
            every { repository.getDevicesTree(macAddress) } returns listOf(device) + descendants

            service.getDevicesFromDevice(macAddress).shouldNotBeNull() shouldHaveSize 3 shouldBe listOf(device) + descendants
        }

        test("should be empty if the specified device does not exist") {
            every { repository.getDeviceByMacAddress(macAddress) } returns null
            service.getDevicesFromDevice(macAddress) shouldBe null
            verify(exactly = 0) { repository.getDevicesTree(any()) }
        }
    }

    context("should register device") {

        test("should register device without linked device") {
            val device = device(registeredBy = clientId)
            every { repository.createDevice(match { with(device) { it.macAddress == macAddress && it.deviceType == deviceType } }) } returns device

            service.registerDevice(CreateDevice(device.macAddress, device.deviceType, null)) shouldBe device
            verify(exactly = 0) { repository.getDeviceByMacAddress(any()) }
        }

        test("should register device with linked device") {
            val root = device(registeredBy = clientId)
            val device = device(registeredBy = clientId, uplinkMacAddress = root.macAddress, uplinkDeviceId = root.id)

            every { repository.getDeviceByMacAddress(root.macAddress) } returns root
            every {
                repository.createDevice(
                    match {
                        with(device) {
                            it.macAddress == macAddress && it.deviceType == deviceType && it.uplinkMacAddress == device.uplinkMacAddress && it.uplinkDeviceId == root.id
                        }
                    }
                )
            } returns device

            service.registerDevice(CreateDevice(device.macAddress, device.deviceType, device.uplinkMacAddress)) shouldBe device
        }

        test("should throw an exception if linked device does not exist") {
            val uplinkMacAddress = faker.internet.macAddress()
            val device = device(registeredBy = clientId)
            every { repository.getDeviceByMacAddress(any()) } returns null
            shouldThrow<UplinkDeviceDoesNotExistException> { service.registerDevice(CreateDevice(device.macAddress, device.deviceType, uplinkMacAddress)) } should {
                it.message shouldBe "Uplink device with $uplinkMacAddress address does not exist"
            }
        }
    }
})
