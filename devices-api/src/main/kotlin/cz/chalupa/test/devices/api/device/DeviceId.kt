package cz.chalupa.test.devices.api.device

import cz.chalupa.test.devices.api.domain.Id
import cz.chalupa.test.devices.api.domain.JooqIdConverter
import java.util.UUID

class DeviceId(value: UUID = UUID.randomUUID()) : Id<UUID>(value)

class DeviceIdJooqConverter : JooqIdConverter<UUID, DeviceId>(UUID::class, DeviceId::class, ::DeviceId)
