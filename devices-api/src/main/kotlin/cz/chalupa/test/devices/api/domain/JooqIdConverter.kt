package cz.chalupa.test.devices.api.domain

import org.jooq.impl.AbstractConverter
import kotlin.reflect.KClass

abstract class JooqIdConverter<DB : Comparable<DB>, ID : Id<DB>>(
    dbType: KClass<DB>,
    idClass: KClass<ID>,
    private val idConstructor: (DB) -> ID,
) : AbstractConverter<DB, ID>(dbType.java, idClass.java) {

    override fun from(databaseObject: DB?): ID? {
        return databaseObject?.let { idConstructor(it) }
    }

    override fun to(userObject: ID?): DB? {
        return userObject?.value
    }
}
