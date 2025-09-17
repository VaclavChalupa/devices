package cz.chalupa.test.devices.api.device

import com.ninjasquad.springmockk.MockkBean
import cz.chalupa.test.devices.api.ApiExceptionHandler
import cz.chalupa.test.devices.api.auth.AuthConfiguration
import cz.chalupa.test.devices.api.auth.BasicAuthConfiguration
import cz.chalupa.test.devices.api.client
import cz.chalupa.test.devices.api.client.ClientService
import cz.chalupa.test.devices.api.device
import cz.chalupa.test.devices.api.device.DeviceTypeApiEnum.Companion.toDto
import cz.chalupa.test.devices.api.faker
import cz.chalupa.test.devices.db.enums.DeviceType
import io.kotest.core.spec.style.FunSpec
import io.mockk.clearAllMocks
import io.mockk.every
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DuplicateKeyException
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@ActiveProfiles("test")
@WebMvcTest(controllers = [DeviceController::class])
@Import(AuthConfiguration::class, BasicAuthConfiguration::class, ApiExceptionHandler::class)
class DeviceControllerTest(
    private val mockMvc: MockMvc,
    @MockkBean(relaxed = true) private val clientService: ClientService,
    @MockkBean(relaxed = true) private val service: DeviceService,
) : FunSpec({

    val client = client()
    val credentials = httpBasic("test", "test")

    beforeAny {
        clearAllMocks()
        every { clientService.findClientId(client.name) } returns client.id
    }

    context("should handle auth") {

        test("should get unauthorized if credentials not provided") {
            mockMvc.get(DeviceController.PATH) {
                accept = MediaType.APPLICATION_JSON
            }.andExpect {
                status { isUnauthorized() }
            }
        }

        test("should get unauthorized if credentials are invalid") {
            mockMvc.get(DeviceController.PATH) {
                accept = MediaType.APPLICATION_JSON
                with(httpBasic("invalid", "invalid"))
            }.andExpect {
                status { isUnauthorized() }
            }
        }
    }

    test("should get all devices") {
        val deviceA = device(registeredBy = client.id, deviceType = DeviceType.GATEWAY)
        val deviceB = device(registeredBy = client.id, deviceType = DeviceType.SWITCH)
        val deviceC = device(registeredBy = client.id, deviceType = DeviceType.ACCESS_POINT)
        every { service.getAllDevices() } returns listOf(deviceA, deviceB, deviceC)

        mockMvc.get(DeviceController.PATH) {
            accept = MediaType.APPLICATION_JSON
            with(credentials)
        }.andDo { print() }.andExpect {
            status { isOk() }
            content { contentType(MediaType.APPLICATION_JSON) }
            content {
                json(
                    """
                    {
                      "data": [
                        {
                          "macAddress": "${deviceA.macAddress}",
                          "deviceType": "Gateway"
                        },
                        {
                          "macAddress": "${deviceB.macAddress}",
                          "deviceType": "Switch"
                        },
                        {
                          "macAddress": "${deviceC.macAddress}",
                          "deviceType": "Access Point"
                        }
                      ]
                    }
                    """.trimIndent()
                )
            }
        }
    }

    context("should get device by mac address") {

        test("should get device if exists") {
            val device = device(registeredBy = client.id)
            every { service.getDevice(device.macAddress) } returns device

            mockMvc.get("${DeviceController.PATH}/${device.macAddress}") {
                accept = MediaType.APPLICATION_JSON
                with(credentials)
            }.andDo { print() }.andExpect {
                status { isOk() }
                content { contentType(MediaType.APPLICATION_JSON) }
                content {
                    json(
                        """
                        {
                          "macAddress": "${device.macAddress}",
                          "deviceType": "${device.deviceType.toDto().value}"
                        }
                    """.trimIndent()
                    )
                }
            }
        }

        test("should get 404 if the specified device does not exist") {
            every { service.getDevice(any()) } returns null

            mockMvc.get("${DeviceController.PATH}/${faker.internet.macAddress()}") {
                accept = MediaType.APPLICATION_JSON
                with(credentials)
            }.andDo { print() }.andExpect {
                status { isNotFound() }
            }
        }

    }

    context("should register device") {

        test("should register valid device") {
            val device = device(deviceType = DeviceType.GATEWAY, registeredBy = client.id)
            every { service.registerDevice(CreateDevice(device.macAddress, device.deviceType, null)) } returns device

            mockMvc.post(DeviceController.PATH) {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                with(credentials)
                content = """
                    {
                        "macAddress": "${device.macAddress}",
                        "deviceType": "Gateway"
                    }
                """.trimIndent()
            }.andDo { print() }.andExpect {
                status { isCreated() }
                header { string("Location", "${DeviceController.PATH}/${device.macAddress}") }
            }
        }

        test("should register valid device with uplink") {
            val device = device(deviceType = DeviceType.GATEWAY, registeredBy = client.id, uplinkMacAddress = faker.internet.macAddress(), uplinkDeviceId = DeviceId())
            every { service.registerDevice(CreateDevice(device.macAddress, device.deviceType, device.uplinkMacAddress)) } returns device

            mockMvc.post(DeviceController.PATH) {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                with(credentials)
                content = """
                    {
                        "macAddress": "${device.macAddress}",
                        "deviceType": "Gateway",
                        "uplinkMacAddress": "${device.uplinkMacAddress}"
                    }
                """.trimIndent()
            }.andDo { print() }.andExpect {
                status { isCreated() }
                header { string("Location", "${DeviceController.PATH}/${device.macAddress}") }
            }
        }

        test("should get 400 for invalid mac address") {
            mockMvc.post(DeviceController.PATH) {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                with(credentials)
                content = """
                    {
                        "macAddress": "invalid",
                        "deviceType": "Gateway"
                    }
                """.trimIndent()
            }.andDo { print() }.andExpect {
                status { isBadRequest() }
            }
        }

        test("should get 400 for invalid uplink mac address") {
            mockMvc.post(DeviceController.PATH) {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                with(credentials)
                content = """
                    {
                        "macAddress": "${faker.internet.macAddress()}",
                        "deviceType": "Gateway",
                        "uplinkMacAddress": "invalid"
                    }
                """.trimIndent()
            }.andDo { print() }.andExpect {
                status { isBadRequest() }
            }
        }

        test("should get 409 when the specified mac address already exist") {
            every { service.registerDevice(any()) } throws DuplicateKeyException("Duplicate key")

            mockMvc.post(DeviceController.PATH) {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                with(credentials)
                content = """
                    {
                        "macAddress": "${faker.internet.macAddress()}",
                        "deviceType": "Gateway"
                    }
                """.trimIndent()
            }.andDo { print() }.andExpect {
                status { isConflict() }
            }
        }

        test("should get 400 when the specified uplink mac address does not exist") {
            val uplinkMacAddress = faker.internet.macAddress()
            every { service.registerDevice(any()) } throws UplinkDeviceDoesNotExistException(uplinkMacAddress)

            mockMvc.post(DeviceController.PATH) {
                contentType = MediaType.APPLICATION_JSON
                accept = MediaType.APPLICATION_JSON
                with(credentials)
                content = """
                    {
                        "macAddress": "${faker.internet.macAddress()}",
                        "deviceType": "Gateway",
                        "uplinkMacAddress": "$uplinkMacAddress"
                    }
                """.trimIndent()
            }.andDo { print() }.andExpect {
                status { isBadRequest() }
            }
        }

    }

    context("should get devices tree") {
        val deviceA = device(deviceType = DeviceType.GATEWAY, registeredBy = client.id)
        val deviceAA = device(deviceType = DeviceType.SWITCH, registeredBy = client.id, uplinkMacAddress = deviceA.macAddress, uplinkDeviceId = deviceA.id)
        val deviceAAA = device(deviceType = DeviceType.ACCESS_POINT, registeredBy = client.id, uplinkMacAddress = deviceAA.macAddress, uplinkDeviceId = deviceAA.id)
        val deviceAAB = device(deviceType = DeviceType.ACCESS_POINT, registeredBy = client.id, uplinkMacAddress = deviceAA.macAddress, uplinkDeviceId = deviceAA.id)
        val deviceAB = device(deviceType = DeviceType.SWITCH, registeredBy = client.id, uplinkMacAddress = deviceA.macAddress, uplinkDeviceId = deviceA.id)

        val deviceB = device(deviceType = DeviceType.GATEWAY, registeredBy = client.id)
        val deviceBA = device(deviceType = DeviceType.SWITCH, registeredBy = client.id, uplinkMacAddress = deviceB.macAddress, uplinkDeviceId = deviceB.id)
        val deviceBAA = device(deviceType = DeviceType.ACCESS_POINT, registeredBy = client.id, uplinkMacAddress = deviceBA.macAddress, uplinkDeviceId = deviceBA.id)

        val deviceC = device(deviceType = DeviceType.GATEWAY, registeredBy = client.id)

        // orphan
        val orphanParent = device(deviceType = DeviceType.GATEWAY, registeredBy = client.id)
        val deviceDA = device(deviceType = DeviceType.SWITCH, registeredBy = client.id, uplinkMacAddress = orphanParent.macAddress, uplinkDeviceId = orphanParent.id)

        test("should get whole devices tree") {
            every { service.getAllDevices() } returns listOf(deviceA, deviceAA, deviceAAA, deviceAAB, deviceAB, deviceB, deviceBA, deviceBAA, deviceC, deviceDA)

            mockMvc.get("${DeviceController.PATH}/tree") {
                accept = MediaType.APPLICATION_JSON
                with(credentials)
            }.andDo { print() }.andExpect {
                status { isOk() }
                content { contentType(MediaType.APPLICATION_JSON) }
                content {
                    json(
                        """
                        {
                          "roots": [
                            {
                              "macAddress": "${deviceA.macAddress}",
                              "deviceType": "Gateway",
                              "children": [
                                {
                                  "macAddress": "${deviceAA.macAddress}",
                                  "deviceType": "Switch",
                                  "children": [
                                    {
                                      "macAddress": "${deviceAAA.macAddress}",
                                      "deviceType": "Access Point"
                                    },
                                    {
                                      "macAddress": "${deviceAAB.macAddress}",
                                      "deviceType": "Access Point"
                                    }
                                  ]
                                },
                                {
                                  "macAddress": "${deviceAB.macAddress}",
                                  "deviceType": "Switch"
                                }
                              ]
                            },
                            {
                              "macAddress": "${deviceB.macAddress}",
                              "deviceType": "Gateway",
                              "children": [
                                {
                                  "macAddress": "${deviceBA.macAddress}",
                                  "deviceType": "Switch",
                                  "children": [
                                    {
                                      "macAddress": "${deviceBAA.macAddress}",
                                      "deviceType": "Access Point"
                                    }
                                  ]
                                }
                              ]
                            },
                            {
                              "macAddress": "${deviceC.macAddress}",
                              "deviceType": "Gateway"
                            },
                            {
                              "macAddress": "${deviceDA.macAddress}",
                              "deviceType": "Switch"
                            }
                          ]
                        }
                        """.trimIndent()
                    )
                }
            }
        }

        test("should get devices sub-tree by mac address") {
            every { service.getDevicesFromDevice(deviceA.macAddress) } returns listOf(deviceA, deviceAA, deviceAAA, deviceAAB, deviceAB)

            mockMvc.get("${DeviceController.PATH}/tree/${deviceA.macAddress}") {
                accept = MediaType.APPLICATION_JSON
                with(credentials)
            }.andDo { print() }.andExpect {
                status { isOk() }
                content { contentType(MediaType.APPLICATION_JSON) }
                content {
                    json(
                        """
                        {
                          "macAddress": "${deviceA.macAddress}",
                          "deviceType": "Gateway",
                          "children": [
                            {
                              "macAddress": "${deviceAA.macAddress}",
                              "deviceType": "Switch",
                              "children": [
                                {
                                  "macAddress": "${deviceAAA.macAddress}",
                                  "deviceType": "Access Point"
                                },
                                {
                                  "macAddress": "${deviceAAB.macAddress}",
                                  "deviceType": "Access Point"
                                }
                              ]
                            },
                            {
                              "macAddress": "${deviceAB.macAddress}",
                              "deviceType": "Switch"
                            }
                          ]
                        }
                        """.trimIndent()
                    )
                }
            }
        }

        test("should get 404 if the specified mac address does not exist") {
            every { service.getDevicesFromDevice(deviceA.macAddress) } returns null

            mockMvc.get("${DeviceController.PATH}/tree/${deviceA.macAddress}") {
                accept = MediaType.APPLICATION_JSON
                with(credentials)
            }.andDo { print() }.andExpect {
                status { isNotFound() }
            }
        }

    }

})
