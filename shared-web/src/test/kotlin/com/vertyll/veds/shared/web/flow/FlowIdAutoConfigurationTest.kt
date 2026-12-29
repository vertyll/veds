package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.http.HttpMethod
import org.springframework.scheduling.concurrent.SimpleAsyncTaskScheduler
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import java.time.Duration
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FlowIdAutoConfigurationTest {
    @Test
    fun `a call to another service carries the id of the request`() {
        val builder = RestClient.builder()
        FlowIdAutoConfiguration.Client().flowIdRestClientCustomizer().customize(builder)
        val service = MockRestServiceServer.bindTo(builder).build()
        service.expect(method(HttpMethod.GET)).andExpect(header(FlowId.HEADER, "flow-7")).andRespond(withSuccess())

        FlowId.within("flow-7") {
            builder
                .build()
                .get()
                .uri("/users")
                .retrieve()
                .toBodilessEntity()
        }

        service.verify()
    }

    @Test
    fun `each run of a scheduled job has an id of its own`() {
        val logged = LinkedBlockingQueue<String>()
        SimpleAsyncTaskScheduler().use { scheduler ->
            FlowIdAutoConfiguration().flowIdSchedulerCustomizer().customize(scheduler)
            scheduler.scheduleWithFixedDelay(
                { logged.add(MDC.get(FlowId.LOG_KEY).orEmpty()) },
                Duration.ofMillis(1),
            )

            val first = assertNotNull(logged.poll(5, TimeUnit.SECONDS))
            val second = assertNotNull(logged.poll(5, TimeUnit.SECONDS))

            assertTrue(first.isNotEmpty() && second.isNotEmpty())
            assertNotEquals(first, second)
        }
    }
}
