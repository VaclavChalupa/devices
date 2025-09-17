package cz.chalupa.test.devices.api.device

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonValue
import cz.chalupa.test.devices.api.device.DeviceController.Companion.PATH
import cz.chalupa.test.devices.api.device.DeviceDto.Companion.toDto
import cz.chalupa.test.devices.api.device.DeviceTypeApiEnum.Companion.toDto
import cz.chalupa.test.devices.api.device.DevicesTreeDto.Companion.toTreeDto
import cz.chalupa.test.devices.db.enums.DeviceType
import cz.chalupa.test.devices.db.tables.pojos.Device
import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import kotlin.reflect.KClass

@RestController
@RequestMapping(PATH)
class DeviceController(
    private val service: DeviceService,
) {

    companion object {
        const val PATH = "/api/devices"
    }

    @GetMapping
    fun getAllDevices(): DevicesDto {
        return DevicesDto(data = service.getAllDevices().map { it.toDto() })
    }

    @GetMapping("/{macAddress}")
    fun getDevice(@PathVariable macAddress: String): ResponseEntity<DeviceDto> {
        return service.getDevice(macAddress)?.let { ResponseEntity.ok(it.toDto()) } ?: ResponseEntity.notFound().build()
    }

    @GetMapping("/tree")
    fun getDevicesTree(): DevicesTreeDto {
        return DevicesTreeDto(roots = service.getAllDevices().toTreeDto())

    }

    @GetMapping("/tree/{macAddress}")
    fun getDevicesTree(@PathVariable macAddress: String): ResponseEntity<DeviceNodeDto> {
        return service.getDevicesFromDevice(macAddress)?.let { ResponseEntity.ok(it.toTreeDto().first()) } ?: ResponseEntity.notFound().build()
    }

    @PostMapping
    fun registerDevice(@Valid @RequestBody device: CreateDeviceDto): ResponseEntity<Void> {
        val created = service.registerDevice(device.toCreateDevice())
        return ResponseEntity.created(URI.create("$PATH/${created.macAddress}")).build()
    }

}

data class DevicesDto(val data: List<DeviceDto>)

data class DeviceDto(
    val macAddress: String,
    val deviceType: DeviceTypeApiEnum,
) {

    companion object {

        fun Device.toDto() = DeviceDto(macAddress, deviceType.toDto())
    }
}

data class DevicesTreeDto(val roots: List<DeviceNodeDto>) {

    companion object {

        fun List<Device>.toTreeDto(): List<DeviceNodeDto> {
            val map = mutableMapOf<DeviceId, DeviceNodeDto>()
            val roots = mutableListOf<DeviceNodeDto>()

            forEach { n ->
                val node = DeviceNodeDto(n.macAddress, n.deviceType.toDto(), null, n.id, n.uplinkDeviceId)
                map[n.id] = node
            }

            map.values.forEach { node ->
                if (node.uplinkDeviceId == null) {
                    roots.add(node)
                } else {
                    val parent = map[node.uplinkDeviceId]
                    if (parent != null) {
                        if (parent.children != null) {
                            parent.children?.add(node)
                        } else {
                            parent.children = mutableListOf(node)
                        }
                    } else {
                        roots.add(node) // put orphans to root
                    }
                }
            }

            return roots
        }
    }
}

@JsonInclude(JsonInclude.Include.NON_NULL)
data class DeviceNodeDto(
    val macAddress: String,
    val deviceType: DeviceTypeApiEnum,
    var children: MutableList<DeviceNodeDto>?,

    @JsonIgnore val id: DeviceId,
    @JsonIgnore val uplinkDeviceId: DeviceId?,
)

data class CreateDeviceDto(

    @field:MacAddress
    val macAddress: String,

    val deviceType: DeviceTypeApiEnum,

    @field:MacAddress
    val uplinkMacAddress: String? = null,
) {

    fun toCreateDevice() = CreateDevice(macAddress, deviceType.toDeviceType(), uplinkMacAddress)
}

enum class DeviceTypeApiEnum(
    @get:JsonValue val value: String,
) {

    GATEWAY("Gateway"),
    SWITCH("Switch"),
    ACCESS_POINT("Access Point"),
    ;

    companion object {

        @JvmStatic
        @JsonCreator
        fun fromValue(value: String): DeviceTypeApiEnum = entries.firstOrNull { it.value == value } ?: throw IllegalArgumentException("Unknown device type: $value")

        fun DeviceType.toDto() = DeviceTypeApiEnum.valueOf(name)
    }

    fun toDeviceType(): DeviceType = DeviceType.valueOf(name)
}

@Target(AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [MacAddressValidator::class])
annotation class MacAddress(
    val message: String = "Invalid MAC address",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class MacAddressValidator : ConstraintValidator<MacAddress, String> {

    companion object {
        private val regex = Regex("^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}(:[0-9A-Fa-f]{2}){0,2}$")
    }

    override fun isValid(value: String?, context: ConstraintValidatorContext) = value?.let { regex.matches(value) } ?: true
}
