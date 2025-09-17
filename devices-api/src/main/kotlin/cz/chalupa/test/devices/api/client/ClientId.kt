package cz.chalupa.test.devices.api.client

import cz.chalupa.test.devices.api.domain.Id
import cz.chalupa.test.devices.api.domain.JooqIdConverter
import java.util.UUID

class ClientId(value: UUID = UUID.randomUUID()) : Id<UUID>(value)

class ClientIdJooqConverter : JooqIdConverter<UUID, ClientId>(UUID::class, ClientId::class, ::ClientId)
