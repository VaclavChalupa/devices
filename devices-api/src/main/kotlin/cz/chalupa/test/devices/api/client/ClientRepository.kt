package cz.chalupa.test.devices.api.client

import cz.chalupa.test.devices.db.tables.Client.Companion.CLIENT
import cz.chalupa.test.devices.db.tables.pojos.Client
import org.jooq.DSLContext
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class ClientRepository(
    private val dsl: DSLContext,
) {

    @Transactional(readOnly = true)
    fun getClient(name: String): Client? = dsl.selectFrom(CLIENT).where(CLIENT.NAME.eq(name)).fetchOneInto(Client::class.java)

}
