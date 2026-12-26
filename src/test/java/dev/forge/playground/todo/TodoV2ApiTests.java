package dev.forge.playground.todo;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class TodoV2ApiTests {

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
    void ac1_returnsFirstPageWithMetadata() throws Exception {
        createTodos(25);

        mvc.perform(get("/v2/todos").param("page", "0").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[19].id").value(20));
    }

    @Test
    void ac2_appliesDefaultPageAndSize() throws Exception {
        createTodos(25);

        mvc.perform(get("/v2/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(20)))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[19].id").value(20));
    }

    @Test
    void ac3_capsPageSizeAt100() throws Exception {
        createTodos(150);

        mvc.perform(get("/v2/todos").param("page", "0").param("size", "150"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").value(150))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(100)))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[99].id").value(100));
    }

    @Test
    void ac4_returnsEmptyItemsForOutOfBoundsPage() throws Exception {
        createTodos(5);

        mvc.perform(get("/v2/todos").param("page", "99").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(99))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void ac5_returns400WhenSizeIsZero() throws Exception {
        createTodos(1);

        mvc.perform(get("/v2/todos").param("page", "0").param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ac6_returns400WhenPageIsNegative() throws Exception {
        createTodos(1);

        mvc.perform(get("/v2/todos").param("page", "-1").param("size", "20"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ac7_returns400WhenSizeIsNonNumeric() throws Exception {
        createTodos(1);

        mvc.perform(get("/v2/todos").param("size", "invalid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ac8_v1GetTodosRemainsUnpaginated() throws Exception {
        createTodos(3);

        mvc.perform(get("/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void ac9_returnsItemsSortedByIdAscending() throws Exception {
        jdbcTemplate.execute("INSERT INTO todos (id, title, done, version) VALUES (10, 'Todo 10', false, 0)");
        jdbcTemplate.execute("INSERT INTO todos (id, title, done, version) VALUES (5, 'Todo 5', false, 0)");
        jdbcTemplate.execute("INSERT INTO todos (id, title, done, version) VALUES (20, 'Todo 20', false, 0)");

        mvc.perform(get("/v2/todos").param("page", "0").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.items[0].id").value(5))
                .andExpect(jsonPath("$.items[1].id").value(10))
                .andExpect(jsonPath("$.items[2].id").value(20));
    }

    private void createTodos(int count) {
        List<Todo> todos = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            todos.add(new Todo("Todo " + i, false));
        }
        repository.saveAll(todos);
    }
}
