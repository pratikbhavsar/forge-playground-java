package dev.forge.playground.todo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class TodoV2CountApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TodoRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
        jdbcTemplate.execute("ALTER TABLE todos ALTER COLUMN id RESTART WITH 1");
    }

    @Test
    void ac1_countAllTodos() throws Exception {
        repository.save(new Todo("Buy milk", false));
        repository.save(new Todo("Call Bob", true));

        mvc.perform(get("/v2/todos/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2));
    }

    @Test
    void ac2_countTodosFilteredByDone() throws Exception {
        repository.save(new Todo("Buy milk", false));
        repository.save(new Todo("Call Bob", true));

        mvc.perform(get("/v2/todos/count").param("done", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void ac3_countTodosFilteredBySearchQuery() throws Exception {
        repository.save(new Todo("Buy milk", false));
        repository.save(new Todo("Call Bob", true));

        mvc.perform(get("/v2/todos/count").param("q", "milk"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void ac4_countTodosFilteredBySearchQueryAndDone() throws Exception {
        repository.save(new Todo("Buy milk", false));
        repository.save(new Todo("Buy eggs", true));
        repository.save(new Todo("Call Bob", false));

        mvc.perform(get("/v2/todos/count").param("q", "Buy").param("done", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void ac5_countWithQueryExceedingMaxLengthReturns400() throws Exception {
        String longQuery = "a".repeat(201);

        mvc.perform(get("/v2/todos/count").param("q", longQuery))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400));
    }
}
