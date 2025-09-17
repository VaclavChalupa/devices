package cz.chalupa.test.devices.api

import cz.chalupa.test.devices.api.client.ClientId
import cz.chalupa.test.devices.api.device.DeviceId
import cz.chalupa.test.devices.db.tables.Client.Companion.CLIENT
import cz.chalupa.test.devices.db.tables.Device.Companion.DEVICE
import cz.chalupa.test.devices.db.tables.pojos.Client
import cz.chalupa.test.devices.db.tables.pojos.Device
import cz.chalupa.test.devices.db.tables.records.ClientRecord
import cz.chalupa.test.devices.db.tables.records.DeviceRecord
import org.jooq.DSLContext
import org.jooq.Table
import org.jooq.TableField
import org.jooq.impl.UpdatableRecordImpl
import org.springframework.stereotype.Repository
import org.springframework.stereotype.Service

@Service
class TestRepositoryFactory(
    private val clientRepository: ClientTestRepository,
    private val deviceRepository: DeviceTestRepository,
) {

    fun createClient(client: Client = client()) = client.let {
        it.copy(id = clientRepository.create(it)!!)
    }

    fun createDevice(device: Device = device(registeredBy = createClient().id)) = device.let {
        it.copy(id = deviceRepository.create(it)!!)
    }
}

@Repository
class ClientTestRepository(
    dsl: DSLContext,
) : CrudRepository<Client, ClientRecord, cz.chalupa.test.devices.db.tables.Client, ClientId?>(
    dsl,
    CLIENT.ID,
    CLIENT,
)

@Repository
class DeviceTestRepository(
    dsl: DSLContext,
) : CrudRepository<Device, DeviceRecord, cz.chalupa.test.devices.db.tables.Device, DeviceId?>(
    dsl,
    DEVICE.ID,
    DEVICE,
)

open class CrudRepository<POJO : Any, RECORD : UpdatableRecordImpl<RECORD>, TABLE : Table<RECORD>, ID>(
    private val dsl: DSLContext,
    private val idField: TableField<RECORD, ID>,
    private val table: TABLE,
) {

    open fun create(entity: POJO): ID {
        return dsl.newRecord(table, entity).apply { store() }.run { get(idField) }
    }
}
