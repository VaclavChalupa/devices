package cz.chalupa.test.devices.api

import com.github.dockerjava.api.model.ExposedPort
import com.github.dockerjava.api.model.HostConfig
import com.github.dockerjava.api.model.PortBinding
import com.github.dockerjava.api.model.Ports
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.jdbc.Sql
import org.testcontainers.containers.PostgreSQLContainer

@ActiveProfiles("test")
@Sql(scripts = ["/sql/cleanup.sql"], executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    classes = [DevicesApiApplication::class],
)
abstract class SpringIntegrationTest(body: FunSpec.() -> Unit = {}) : FunSpec(body) {

    override fun extensions() = listOf(SpringExtension)

    companion object {

        init {
            PostgreSQLContainer("postgres:16.2").apply {
                withDatabaseName("test-devices")
                withUsername("test-devices")
                withPassword("test-devices")
                withExposedPorts(5432)
                withCreateContainerCmdModifier {
                    it.withHostConfig(HostConfig().withPortBindings(PortBinding(Ports.Binding.bindPort(55432), ExposedPort(5432))))
                }
            }.start()
        }
    }
}
