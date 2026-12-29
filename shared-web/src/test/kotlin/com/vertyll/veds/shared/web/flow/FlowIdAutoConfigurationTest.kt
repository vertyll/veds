package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient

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
}
