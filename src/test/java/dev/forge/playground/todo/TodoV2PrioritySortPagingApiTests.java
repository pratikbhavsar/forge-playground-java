package dev.forge.playground.todo;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class TodoV2PrioritySortPagingApiTests {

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
    void returnsPrioritySortedPagesWithoutSearchQuery() throws Exception {
        repository.save(new Todo("Task 1", false, Priority.LOW));
        repository.save(new Todo("Task 2", false, Priority.MEDIUM));
        repository.save(new Todo("Task 3", false, Priority.HIGH));
        repository.save(new Todo("Task 4", false, Priority.HIGH));
        repository.save(new Todo("Task 5", false, Priority.LOW));

        mvc.perform(get("/v2/todos").param("sort", "priority").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(3))
                .andExpect(jsonPath("$.items[1].id").value(4));

        mvc.perform(get("/v2/todos").param("sort", "priority").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(2))
                .andExpect(jsonPath("$.items[1].id").value(1));
    }

    @Test
    void returnsPrioritySortedPagesWithSearchQuery() throws Exception {
        repository.save(new Todo("Buy milk", false, Priority.LOW));
        repository.save(new Todo("Buy bread", false, Priority.MEDIUM));
        repository.save(new Todo("Buy eggs", false, Priority.HIGH));
        repository.save(new Todo("Sell car", false, Priority.HIGH));
        repository.save(new Todo("Buy butter", false, Priority.HIGH));

        mvc.perform(get("/v2/todos").param("q", "Buy").param("sort", "priority").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(3))
                .andExpect(jsonPath("$.items[1].id").value(5));

        mvc.perform(get("/v2/todos").param("q", "Buy").param("sort", "priority").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(2))
                .andExpect(jsonPath("$.items[1].id").value(1));
    }

    @Test
    void returnsIdSortedPagesWhenQueryProvidedWithoutSort() throws Exception {
        repository.save(new Todo("Buy milk", false, Priority.LOW));
        repository.save(new Todo("Buy bread", false, Priority.MEDIUM));
        repository.save(new Todo("Buy eggs", false, Priority.HIGH));
        repository.save(new Todo("Sell car", false, Priority.HIGH));
        repository.save(new Todo("Buy butter", false, Priority.HIGH));

        mvc.perform(get("/v2/todos").param("q", "Buy").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[1].id").value(2));

        mvc.perform(get("/v2/todos").param("q", "Buy").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(3))
                .andExpect(jsonPath("$.items[1].id").value(5));
    }
}
