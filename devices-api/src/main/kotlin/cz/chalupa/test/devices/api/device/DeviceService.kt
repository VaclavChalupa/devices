package cz.chalupa.test.devices.api.device

import cz.chalupa.test.devices.api.auth.AuthContext
import cz.chalupa.test.devices.api.auth.AuthenticatedClient
import cz.chalupa.test.devices.api.auth.client
import cz.chalupa.test.devices.db.enums.DeviceType
import cz.chalupa.test.devices.db.tables.pojos.Device
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class DeviceService(
    private val authContext: AuthContext,
    private val repository: DeviceRepository,
) {

    companion object {
        private val log: Logger = LoggerFactory.getLogger(DeviceService::class.java)
    }

    fun getAllDevices(): List<Device> {
        log.info("action=getAllDevices status=start")
        val devices = repository.getAllDevices()
        log.info("action=getAllDevices status=end devices=${devices.size}")
        return devices
    }

    fun getDevice(macAddress: String): Device? {
        log.info("action=getDevice status=start macAddress=$macAddress")
        val device = repository.getDeviceByMacAddress(macAddress)
        log.info("action=getAllDevices status=end macAddress=$macAddress device=$device")
        return device
    }

    fun getDevicesFromDevice(macAddress: String): List<Device>? {
        log.info("action=getDevicesTreeFromDevice status=start from=$macAddress")
        val devices = repository.getDeviceByMacAddress(macAddress)?.let { repository.getDevicesTree(it.macAddress) }
        log.info("action=getDevicesTreeFromDevice status=end from=$macAddress devices=${devices?.size}")
        return devices
    }

    fun registerDevice(createDevice: CreateDevice): Device {
        log.info("action=registerDevice status=start device=$createDevice")

        val uplinkDevice = createDevice.uplinkMacAddress?.let {
            repository.getDeviceByMacAddress(createDevice.uplinkMacAddress) ?: throw UplinkDeviceDoesNotExistException(createDevice.uplinkMacAddress)
        }
        val device = repository.createDevice(createDevice.toNewDevice(authContext.client, uplinkDevice))
        log.info("action=registerDevice status=end device=$device")
        return device
    }

}

data class CreateDevice(
    val macAddress: String,
    val type: DeviceType,
    val uplinkMacAddress: String?,
) {

    fun toNewDevice(
        client: AuthenticatedClient,
        uplinkDevice: Device?,
    ) = Device(
        id = DeviceId(),
        macAddress = macAddress,
        deviceType = type,
        uplinkMacAddress = uplinkDevice?.macAddress,
        uplinkDeviceId = uplinkDevice?.id,
        registeredAt = Instant.now(),
        registeredBy = client.clientId,
    )
}

class UplinkDeviceDoesNotExistException(uplinkMacAddress: String) : Exception("Uplink device with $uplinkMacAddress address does not exist")
