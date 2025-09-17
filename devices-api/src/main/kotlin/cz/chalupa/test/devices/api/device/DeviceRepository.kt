package cz.chalupa.test.devices.api.device

import cz.chalupa.test.devices.api.client.ClientId
import cz.chalupa.test.devices.db.enums.DeviceType
import cz.chalupa.test.devices.db.tables.Device.Companion.DEVICE
import cz.chalupa.test.devices.db.tables.pojos.Device
import org.jooq.CommonTableExpression
import org.jooq.DSLContext
import org.jooq.Record8
import org.jooq.impl.DSL
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Repository
class DeviceRepository(
    private val dsl: DSLContext,
) {

    companion object {
        const val TABLE_NAME = "t"
        const val DEPTH_FIELD = "depth"
    }

    @Transactional(readOnly = true)
    fun getAllDevices(): List<Device> = dsl.selectFrom(DEVICE).orderBy(DEVICE.DEVICE_TYPE).fetchInto(Device::class.java)

    @Transactional(readOnly = true)
    fun getDeviceByMacAddress(macAddress: String) = dsl.selectFrom(DEVICE).where(DEVICE.MAC_ADDRESS.eq(macAddress)).fetchOneInto(Device::class.java)

    @Transactional
    fun createDevice(device: Device): Device {
        dsl
            .insertInto(DEVICE)
            .set(DEVICE.ID, device.id)
            .set(DEVICE.MAC_ADDRESS, device.macAddress)
            .set(DEVICE.DEVICE_TYPE, device.deviceType)
            .set(DEVICE.UPLINK_MAC_ADDRESS, device.uplinkMacAddress)
            .set(DEVICE.UPLINK_DEVICE_ID, device.uplinkDeviceId)
            .set(DEVICE.REGISTERED_BY, device.registeredBy)
            .set(DEVICE.REGISTERED_AT, device.registeredAt)
            .execute()

        return getDeviceById(device.id)
    }

    @Transactional(readOnly = true)
    fun getDevicesTree(macAddress: String): List<Device> {
        val t: CommonTableExpression<Record8<DeviceId?, DeviceType?, String?, String?, DeviceId?, Instant?, ClientId?, Int>> = DSL.name(TABLE_NAME)
            .fields(
                DEVICE.ID.name,
                DEVICE.DEVICE_TYPE.name,
                DEVICE.MAC_ADDRESS.name,
                DEVICE.UPLINK_MAC_ADDRESS.name,
                DEVICE.UPLINK_DEVICE_ID.name,
                DEVICE.REGISTERED_AT.name,
                DEVICE.REGISTERED_BY.name,
                DEPTH_FIELD,
            )
            .`as`(
                // Roots
                DSL.select(
                    DEVICE.ID,
                    DEVICE.DEVICE_TYPE,
                    DEVICE.MAC_ADDRESS,
                    DEVICE.UPLINK_MAC_ADDRESS,
                    DEVICE.UPLINK_DEVICE_ID,
                    DEVICE.REGISTERED_AT,
                    DEVICE.REGISTERED_BY,
                    DSL.inline(0).`as`(DEPTH_FIELD)
                )
                    .from(DEVICE)
                    .where(DEVICE.MAC_ADDRESS.eq(macAddress))
                    .unionAll(
                        // Recursive nodes
                        DSL.select(
                            DEVICE.ID,
                            DEVICE.DEVICE_TYPE,
                            DEVICE.MAC_ADDRESS,
                            DEVICE.UPLINK_MAC_ADDRESS,
                            DEVICE.UPLINK_DEVICE_ID,
                            DEVICE.REGISTERED_AT,
                            DEVICE.REGISTERED_BY,
                            DSL.field(DSL.name(TABLE_NAME, DEPTH_FIELD), Int::class.java).add(DSL.inline(1)).`as`(DEPTH_FIELD)
                        )
                            .from(DEVICE)
                            .join(DSL.table(DSL.name(TABLE_NAME)))
                            .on(DEVICE.UPLINK_DEVICE_ID.eq(DSL.field(DSL.name(TABLE_NAME, DEVICE.ID.name), DeviceId::class.java)))
                    )
            )

        return dsl
            .withRecursive(t)
            .select(
                DSL.field(DSL.name(TABLE_NAME, DEVICE.ID.name), DEVICE.ID.type),
                DSL.field(DSL.name(TABLE_NAME, DEVICE.DEVICE_TYPE.name), DEVICE.DEVICE_TYPE.type),
                DSL.field(DSL.name(TABLE_NAME, DEVICE.MAC_ADDRESS.name), DEVICE.MAC_ADDRESS.type),
                DSL.field(DSL.name(TABLE_NAME, DEVICE.UPLINK_MAC_ADDRESS.name), DEVICE.UPLINK_MAC_ADDRESS.type),
                DSL.field(DSL.name(TABLE_NAME, DEVICE.UPLINK_DEVICE_ID.name), DEVICE.UPLINK_DEVICE_ID.type),
                DSL.field(DSL.name(TABLE_NAME, DEVICE.REGISTERED_AT.name), DEVICE.REGISTERED_AT.type),
                DSL.field(DSL.name(TABLE_NAME, DEVICE.REGISTERED_BY.name), DEVICE.REGISTERED_BY.type),
                DSL.field(DSL.name(TABLE_NAME, DEPTH_FIELD), Int::class.java)
            )
            .from(t)
            .orderBy(DSL.field(DSL.name(TABLE_NAME, DEPTH_FIELD), Int::class.java), DSL.field(DSL.name(TABLE_NAME, DEVICE.MAC_ADDRESS.name), String::class.java))
            .fetchInto(Device::class.java)
    }

    private fun getDeviceById(id: DeviceId) = dsl.selectFrom(DEVICE).where(DEVICE.ID.eq(id)).fetchOneInto(Device::class.java)!!
}
