package cz.chalupa.test.devices.api.auth

import cz.chalupa.test.devices.api.auth.BasicAuthConfiguration.BasicAuthProperties
import cz.chalupa.test.devices.api.client.ClientService
import org.springframework.aop.framework.ProxyFactoryBean
import org.springframework.aop.target.ThreadLocalTargetSource
import org.springframework.beans.factory.config.ConfigurableBeanFactory
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import org.springframework.context.annotation.Scope

@Configuration
class AuthConfiguration {

    companion object {
        private const val AUTH_CONTEXT_BEAN_NAME = "authContext"
    }

    @Bean
    fun threadLocalTargetSource(): ThreadLocalTargetSource {
        val targetSource = ThreadLocalTargetSource()
        targetSource.targetBeanName = AUTH_CONTEXT_BEAN_NAME
        return targetSource
    }

    @Primary
    @Bean
    fun proxiedThreadLocalTargetSource(threadLocalTargetSource: ThreadLocalTargetSource): ProxyFactoryBean {
        val factoryBean = ProxyFactoryBean()
        factoryBean.targetSource = threadLocalTargetSource
        return factoryBean
    }

    @Bean(AUTH_CONTEXT_BEAN_NAME)
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    fun authContext(): AuthContext {
        return AuthContext()
    }

    @Bean // ensure the filter is created after proxied auth context
    fun authFilter(
        basicAuthProperties: BasicAuthProperties,
        authContext: AuthContext,
        clientService: ClientService,
    ): FilterRegistrationBean<DummyBasicAuthFilter> {
        val registration = FilterRegistrationBean(DummyBasicAuthFilter(basicAuthProperties, authContext, clientService))
        registration.order = DummyBasicAuthFilter.ORDER
        return registration
    }
}
