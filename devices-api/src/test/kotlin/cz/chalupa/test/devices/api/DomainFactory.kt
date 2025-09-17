package cz.chalupa.test.devices.api

import cz.chalupa.test.devices.api.client.ClientId
import cz.chalupa.test.devices.api.device.DeviceId
import cz.chalupa.test.devices.db.enums.DeviceType
import cz.chalupa.test.devices.db.tables.pojos.Client
import cz.chalupa.test.devices.db.tables.pojos.Device
import io.github.serpro69.kfaker.faker
import java.time.Instant
import java.time.temporal.ChronoUnit

fun client(
    id: ClientId = ClientId(),
    name: String = faker.name.name(),
    createdAt: Instant = Instant.now(),
) = Client(
    id = id,
    name = name,
    createdAt = createdAt.truncatedTo(ChronoUnit.MICROS),
)

fun device(
    id: DeviceId = DeviceId(),
    macAddress: String = faker.internet.macAddress(),
    deviceType: DeviceType = faker.random.nextEnum(DeviceType::class.java),
    uplinkMacAddress: String? = null,
    uplinkDeviceId: DeviceId? = null,
    registeredAt: Instant = Instant.now(),
    registeredBy: ClientId,
) = Device(
    id,
    macAddress,
    deviceType,
    uplinkMacAddress,
    uplinkDeviceId,
    registeredAt.truncatedTo(ChronoUnit.MICROS),
    registeredBy,
)

val faker = faker {}
