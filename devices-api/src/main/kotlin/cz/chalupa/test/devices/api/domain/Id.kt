package cz.chalupa.test.devices.api.domain

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue

open class Id<T : Comparable<T>> @JsonCreator constructor(
    @JsonValue val value: T,
) {

    override fun toString() = value.toString()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Id<*>) return false
        return value == other.value
    }

    override fun hashCode() = value.hashCode()
}
