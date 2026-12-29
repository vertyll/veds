package com.vertyll.veds.projectmanagement.task.infrastructure.web

import com.vertyll.veds.projectmanagement.task.infrastructure.IntegrationTestBase
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.writeText

/** Writes the description of the API out, to `build/openapi`, for the linter. */
@AutoConfigureMockMvc
internal class ApiDescriptionIntegrationTest(
    private val mockMvc: MockMvc,
) : IntegrationTestBase() {
    @Test
    fun `the description of the API is written out for the linter`() {
        val description =
            mockMvc
                .perform(get("/v3/api-docs"))
                .andExpect(status().isOk)
                .andReturn()
                .response
                .contentAsString

        DESCRIPTION.createParentDirectories().writeText(description)

        assertThat(DESCRIPTION).isNotEmptyFile()
    }

    private companion object {
        private val DESCRIPTION: Path = Path.of("build", "openapi", "openapi.json")
    }
}
