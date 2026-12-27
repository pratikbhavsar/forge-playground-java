package dev.forge.playground.todo;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
class TodoPriorityApiTests {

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
    void ac1_createTodoWithPriorityHigh() throws Exception {
        Map<String, Object> body = Map.of(
                "title", "Submit expense report",
                "priority", "HIGH"
        );

        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Submit expense report"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void ac2_createTodoDefaultsPriorityToMedium() throws Exception {
        Map<String, Object> body = Map.of(
                "title", "Buy groceries"
        );

        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Buy groceries"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void ac3_createTodoRejectsInvalidPriority() throws Exception {
        Map<String, Object> body = Map.of(
                "title", "Task with invalid priority",
                "priority", "URGENT"
        );

        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$..*").value(hasItem("priority")));
    }

    @Test
    void ac4_getTodoReturnsPriorityLow() throws Exception {
        Map<String, Object> createBody = Map.of(
                "title", "Read book",
                "priority", "LOW"
        );
        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated());

        mvc.perform(get("/todos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Read book"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(jsonPath("$.priority").value("LOW"));
    }

    @Test
    void ac5_putTodoUpdatesPriorityToHigh() throws Exception {
        Map<String, Object> createBody = Map.of(
                "title", "Task 1"
        );
        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated());

        Map<String, Object> putBody = Map.of(
                "title", "Task 1 updated",
                "done", false,
                "priority", "HIGH"
        );

        mvc.perform(put("/todos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(putBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Task 1 updated"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void ac6_putTodoResetsOmittedPriorityToMedium() throws Exception {
        Map<String, Object> createBody = Map.of(
                "title", "Task 1",
                "priority", "HIGH"
        );
        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated());

        Map<String, Object> putBody = Map.of(
                "title", "Task 1 reset",
                "done", true
        );

        mvc.perform(put("/todos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(putBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Task 1 reset"))
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));
    }

    @Test
    void ac7_patchTodoUpdatesPriorityToHigh() throws Exception {
        Map<String, Object> createBody = Map.of(
                "title", "Task 1",
                "priority", "LOW"
        );
        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated());

        Map<String, Object> patchBody = Map.of(
                "priority", "HIGH"
        );

        mvc.perform(patch("/todos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Task 1"))
                .andExpect(jsonPath("$.done").value(false))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void ac8_patchTodoPreservesPriorityWhenOmitted() throws Exception {
        Map<String, Object> createBody = Map.of(
                "title", "Task 1",
                "priority", "HIGH"
        );
        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated());

        Map<String, Object> patchBody = Map.of(
                "done", true
        );

        mvc.perform(patch("/todos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Task 1"))
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void ac9_getV2TodosIncludesPriorityInItems() throws Exception {
        Map<String, Object> createBody = Map.of(
                "title", "Task 1"
        );
        mvc.perform(post("/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createBody)))
                .andExpect(status().isCreated());

        mvc.perform(get("/v2/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Task 1"))
                .andExpect(jsonPath("$.items[0].done").value(false))
                .andExpect(jsonPath("$.items[0].priority").value("MEDIUM"));
    }
}
