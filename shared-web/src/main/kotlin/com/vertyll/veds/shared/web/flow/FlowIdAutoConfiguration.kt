package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import jakarta.servlet.DispatcherType
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.restclient.RestClientCustomizer
import org.springframework.boot.task.SimpleAsyncTaskSchedulerCustomizer
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered

/**
 * Has every service take, log, return and pass on the flow id of a request, without declaring anything.
 */
@Configuration(proxyBeanMethods = false)
class FlowIdAutoConfiguration {
    /** Gives each run of a scheduled job, which no request began, an id of its own. */
    @Bean
    fun flowIdSchedulerCustomizer(): SimpleAsyncTaskSchedulerCustomizer =
        SimpleAsyncTaskSchedulerCustomizer { scheduler ->
            scheduler.setTaskDecorator { run -> Runnable { FlowId.within(FlowId.of(null)) { run.run() } } }
        }

    /** The filter of a servlet service. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    internal class Servlet {
        /** Before every other filter, so that what they log and refuse has the id too. */
        @Bean
        fun flowIdFilter(): FilterRegistrationBean<FlowIdFilter> =
            FilterRegistrationBean(FlowIdFilter()).apply {
                order = Ordered.HIGHEST_PRECEDENCE
                setDispatcherTypes(DispatcherType.REQUEST, DispatcherType.ASYNC, DispatcherType.ERROR)
            }
    }

    /** The filter of the gateway. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
    internal class Reactive {
        /** Before every other filter, as in a servlet service. */
        @Bean
        fun reactiveFlowIdFilter(): ReactiveFlowIdFilter = ReactiveFlowIdFilter()
    }

    /** The calls to other services. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RestClientCustomizer::class)
    internal class Client {
        /** Sends the id with every call made through Boot's `RestClient.Builder`. */
        @Bean
        fun flowIdRestClientCustomizer(): RestClientCustomizer =
            RestClientCustomizer { builder ->
                builder.requestInitializer { request -> request.headers.set(FlowId.HEADER, FlowId.current()) }
            }
    }
}
