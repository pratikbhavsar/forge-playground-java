package dev.forge.playground.todo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import(Test500Controller.class)
class ProblemDetailApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TodoRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
        jdbcTemplate.execute("ALTER TABLE todos ALTER COLUMN id RESTART WITH 1");
    }

    @Test
    void ac1_getMissingTodoReturnsProblemDetail404() throws Exception {
        mvc.perform(get("/todos/999"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/todos/999"))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void ac2_postInvalidTodoReturnsProblemDetail400() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("title", "", "done", false));

        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/todos"))
                .andExpect(jsonPath("$..*").value(hasItem("title")));
    }

    @Test
    void ac3_unhandledExceptionReturnsProblemDetail500WithoutStackTrace() throws Exception {
        mvc.perform(get("/test-500-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.instance").value("/test-500-error"))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andExpect(result -> {
                    String content = result.getResponse().getContentAsString();
                    assertThat(content).doesNotContain("RuntimeException", "dev.forge", "Test500Controller");
                });
    }

    @Test
    void ac4_getInvalidIdFormatReturnsProblemDetail400() throws Exception {
        mvc.perform(get("/todos/invalid-id-format"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/todos/invalid-id-format"));
    }

    @Test
    void ac5_patchPreconditionFailedReturnsProblemDetail412() throws Exception {
        Todo todo = repository.save(new Todo("Initial Title", false));
        String staleEtag = "\"" + todo.getVersion() + "\"";
        todo.setTitle("Title Version 2");
        todo = repository.saveAndFlush(todo);

        assertThat(todo.getId()).isEqualTo(1L);

        String body = objectMapper.writeValueAsString(Map.of("title", "Updated Title"));

        mvc.perform(patch("/todos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("If-Match", staleEtag)
                        .content(body))
                .andExpect(status().isPreconditionFailed())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Precondition Failed"))
                .andExpect(jsonPath("$.status").value(412))
                .andExpect(jsonPath("$.instance").value("/todos/1"));
    }
}
