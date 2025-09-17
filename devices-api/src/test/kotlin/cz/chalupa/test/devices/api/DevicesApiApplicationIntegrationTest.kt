package cz.chalupa.test.devices.api

import io.kotest.matchers.shouldBe

class DevicesApiApplicationIntegrationTest : SpringIntegrationTest({

    test("application context should be configured properly") {
        true shouldBe true
    }
})
