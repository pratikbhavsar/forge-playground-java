package dev.forge.playground.todo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class TodoServiceApiTests {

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
    void ac1_createTodoWhenNoTodosExist() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("title", "Buy groceries", "done", false));

        mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Buy groceries"))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void ac2_getTodoByIdWhenTodoExists() throws Exception {
        repository.save(new Todo("Buy groceries", false));

        mvc.perform(get("/todos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Buy groceries"))
                .andExpect(jsonPath("$.done").value(false));
    }

    @Test
    void ac3_getTodoByIdWhenTodoDoesNotExist() throws Exception {
        mvc.perform(get("/todos/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void ac4_deleteTodoWhenTodoExists() throws Exception {
        repository.save(new Todo("Buy groceries", false));

        mvc.perform(delete("/todos/1"))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get("/todos/1"))
                .andExpect(status().isNotFound());
    }
}
