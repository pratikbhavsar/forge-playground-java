package dev.forge.playground.todo;

import static org.hamcrest.Matchers.hasSize;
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
class TodoV2TitleSortApiTests {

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
    void ac1_returnsItemsSortedByTitleCaseInsensitive() throws Exception {
        repository.save(new Todo("Banana", false));
        repository.save(new Todo("cherry", false));
        repository.save(new Todo("apple", false));

        mvc.perform(get("/v2/todos").param("sort", "title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.items[0].id").value(3))
                .andExpect(jsonPath("$.items[0].title").value("apple"))
                .andExpect(jsonPath("$.items[1].id").value(1))
                .andExpect(jsonPath("$.items[1].title").value("Banana"))
                .andExpect(jsonPath("$.items[2].id").value(2))
                .andExpect(jsonPath("$.items[2].title").value("cherry"));
    }

    @Test
    void ac2_breaksTitleTiesByIdAscending() throws Exception {
        repository.save(new Todo("apple", false));
        Todo temp = repository.save(new Todo("temporary", false));
        repository.save(new Todo("Apple", false));
        repository.deleteById(temp.getId());

        mvc.perform(get("/v2/todos").param("sort", "title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].title").value("apple"))
                .andExpect(jsonPath("$.items[1].id").value(3))
                .andExpect(jsonPath("$.items[1].title").value("Apple"));
    }

    @Test
    void ac3_returnsFilteredItemsSortedByTitle() throws Exception {
        repository.save(new Todo("Grape", false));
        repository.save(new Todo("Apple tart", false));
        repository.save(new Todo("apple pie", false));
        repository.save(new Todo("banana", false));

        mvc.perform(get("/v2/todos").param("q", "apple").param("sort", "title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(3))
                .andExpect(jsonPath("$.items[0].title").value("apple pie"))
                .andExpect(jsonPath("$.items[1].id").value(2))
                .andExpect(jsonPath("$.items[1].title").value("Apple tart"));
    }

    @Test
    void ac4_returns400ProblemDetailForInvalidSortValue() throws Exception {
        mvc.perform(get("/v2/todos").param("sort", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void ac5_returnsTitleSortedPagedItemsWithDoneFilter() throws Exception {
        repository.save(new Todo("Banana", false));
        repository.save(new Todo("apple", false));
        repository.save(new Todo("apricot", true));
        repository.save(new Todo("Avocado", false));

        mvc.perform(get("/v2/todos")
                        .param("sort", "title")
                        .param("done", "false")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].id").value(2))
                .andExpect(jsonPath("$.items[0].title").value("apple"))
                .andExpect(jsonPath("$.items[1].id").value(4))
                .andExpect(jsonPath("$.items[1].title").value("Avocado"));
    }
}
