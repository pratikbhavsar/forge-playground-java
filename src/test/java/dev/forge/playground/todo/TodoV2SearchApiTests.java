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
class TodoV2SearchApiTests {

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
    void ac1_searchByTitleCaseInsensitive() throws Exception {
        repository.save(new Todo("Buy groceries", false));
        repository.save(new Todo("BUY MILK", false));
        repository.save(new Todo("Clean house", false));

        mvc.perform(get("/v2/todos").param("q", "buy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Buy groceries"))
                .andExpect(jsonPath("$.items[1].title").value("BUY MILK"));
    }

    @Test
    void ac2_searchByTitleLiteralPercentWildcard() throws Exception {
        repository.save(new Todo("Discount 100% off", false));
        repository.save(new Todo("Discount 100_off", false));
        repository.save(new Todo("Discount 100", false));

        mvc.perform(get("/v2/todos").param("q", "100%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Discount 100% off"));
    }

    @Test
    void ac3_searchByTitleLiteralUnderscoreWildcard() throws Exception {
        repository.save(new Todo("Discount 100% off", false));
        repository.save(new Todo("Discount 100_off", false));
        repository.save(new Todo("Discount 100", false));

        mvc.perform(get("/v2/todos").param("q", "100_"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Discount 100_off"));
    }

    @Test
    void ac4_searchByTitleEmptyQueryReturnsAll() throws Exception {
        repository.save(new Todo("Alpha", false));
        repository.save(new Todo("Beta", false));

        mvc.perform(get("/v2/todos").param("q", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Alpha"))
                .andExpect(jsonPath("$.items[1].title").value("Beta"));
    }

    @Test
    void ac5_searchByTitleBlankQueryReturnsAll() throws Exception {
        repository.save(new Todo("Alpha", false));
        repository.save(new Todo("Beta", false));

        mvc.perform(get("/v2/todos").param("q", "  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Alpha"))
                .andExpect(jsonPath("$.items[1].title").value("Beta"));
    }

    @Test
    void ac6_searchByTitleQueryExceedingMaxLengthReturns400() throws Exception {
        String longQuery = "a".repeat(200) + "A";

        mvc.perform(get("/v2/todos").param("q", longQuery))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/v2/todos"));
    }

    @Test
    void ac7_searchByTitleWithPagination() throws Exception {
        repository.save(new Todo("Matching 1", false));
        repository.save(new Todo("Other 1", false));
        repository.save(new Todo("Matching 2", false));
        repository.save(new Todo("Matching 3", false));
        repository.save(new Todo("Other 2", false));

        mvc.perform(get("/v2/todos").param("q", "Matching").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Matching 1"))
                .andExpect(jsonPath("$.items[1].title").value("Matching 2"));
    }

    @Test
    void ac8_getV2TodosWithoutQueryParameterReturnsAll() throws Exception {
        repository.save(new Todo("Alpha", false));
        repository.save(new Todo("Beta", false));

        mvc.perform(get("/v2/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("Alpha"))
                .andExpect(jsonPath("$.items[1].title").value("Beta"));
    }
    @Test
    void searchByTitleLiteralBackslash() throws Exception {
        repository.save(new Todo("path a\\b", false));
        repository.save(new Todo("path ab", false));

        mvc.perform(get("/v2/todos").param("q", "a\\b"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].title").value("path a\\b"));
    }
}
