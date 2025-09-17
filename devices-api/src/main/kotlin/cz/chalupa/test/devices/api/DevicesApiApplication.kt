package cz.chalupa.test.devices.api

import org.springframework.boot.Banner
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.builder.SpringApplicationBuilder
import java.util.TimeZone

@SpringBootApplication
class DevicesApiApplication

fun main(args: Array<String>) {
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    SpringApplicationBuilder().bannerMode(Banner.Mode.OFF).sources(DevicesApiApplication::class.java).run(*args)
}
