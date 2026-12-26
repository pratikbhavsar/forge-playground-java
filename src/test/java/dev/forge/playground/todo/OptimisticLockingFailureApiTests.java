package dev.forge.playground.todo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import({TestOptimisticLockingController.class, OptimisticLockingFailureApiTests.ConcurrencyTestAspect.class})
class OptimisticLockingFailureApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private TodoRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ConcurrencyTestAspect aspect;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
        jdbcTemplate.execute("ALTER TABLE todos ALTER COLUMN id RESTART WITH 1");
    }

    @Test
    void ac1_putWithStaleIfMatchHeaderReturns412ProblemDetail() throws Exception {
        Todo todo = repository.save(new Todo("Original Title", false));
        assertThat(todo.getId()).isEqualTo(1L);
        assertThat(todo.getVersion()).isNotNull();

        String body = objectMapper.writeValueAsString(Map.of("title", "Stale Update", "done", true));

        mvc.perform(put("/todos/1")
                        .header("If-Match", "\"999\"")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isPreconditionFailed())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Precondition Failed"))
                .andExpect(jsonPath("$.status").value(412))
                .andExpect(jsonPath("$.instance").value("/todos/1"));
    }

    @Test
    void ac2_getTestOptimisticLockingWithIfMatchHeaderReturns412ProblemDetail() throws Exception {
        mvc.perform(get("/test-optimistic-locking")
                        .header("If-Match", "\"1\""))
                .andExpect(status().isPreconditionFailed())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Precondition Failed"))
                .andExpect(jsonPath("$.status").value(412))
                .andExpect(jsonPath("$.instance").value("/test-optimistic-locking"));
    }

    @Test
    void ac3_concurrentPutWithIfMatchHeaderReturnsOne200AndOne412() throws Exception {
        Todo todo = repository.save(new Todo("Original Title", false));
        assertThat(todo.getId()).isEqualTo(1L);
        assertThat(todo.getVersion()).isNotNull();
        String etag = "\"" + todo.getVersion() + "\"";

        aspect.enableSync();

        String body1 = objectMapper.writeValueAsString(Map.of("title", "First Update", "done", true));
        String body2 = objectMapper.writeValueAsString(Map.of("title", "Second Update", "done", true));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<MvcResult> future1 = executor.submit(() ->
                    mvc.perform(put("/todos/1")
                            .header("If-Match", etag)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body1)).andReturn()
            );
            Future<MvcResult> future2 = executor.submit(() ->
                    mvc.perform(put("/todos/1")
                            .header("If-Match", etag)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body2)).andReturn()
            );

            aspect.awaitBothReadAndRelease();

            MvcResult result1 = future1.get(5, TimeUnit.SECONDS);
            MvcResult result2 = future2.get(5, TimeUnit.SECONDS);

            int status1 = result1.getResponse().getStatus();
            int status2 = result2.getResponse().getStatus();

            assertThat(List.of(status1, status2)).containsExactlyInAnyOrder(200, 412);

            MvcResult failedResult = status1 == 412 ? result1 : result2;
            String content = failedResult.getResponse().getContentAsString();

            assertThat(failedResult.getResponse().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            JsonNode jsonNode = objectMapper.readTree(content);
            assertThat(jsonNode.get("type").asText()).isEqualTo("about:blank");
            assertThat(jsonNode.get("title").asText()).isEqualTo("Precondition Failed");
            assertThat(jsonNode.get("status").asInt()).isEqualTo(412);
            assertThat(jsonNode.get("instance").asText()).isEqualTo("/todos/1");

            String successfulTitle = status1 == 200 ? "First Update" : "Second Update";
            mvc.perform(get("/todos/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title").value(successfulTitle));
        } finally {
            aspect.disableSync();
            executor.shutdown();
        }
    }

    @Test
    void ac4_concurrentPutWithoutIfMatchHeaderReturnsOne200AndOne409() throws Exception {
        Todo todo = repository.save(new Todo("Original Title", false));
        assertThat(todo.getId()).isEqualTo(1L);
        assertThat(todo.getVersion()).isNotNull();

        aspect.enableSync();

        String body1 = objectMapper.writeValueAsString(Map.of("title", "First Update", "done", true));
        String body2 = objectMapper.writeValueAsString(Map.of("title", "Second Update", "done", true));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<MvcResult> future1 = executor.submit(() ->
                    mvc.perform(put("/todos/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body1)).andReturn()
            );
            Future<MvcResult> future2 = executor.submit(() ->
                    mvc.perform(put("/todos/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body2)).andReturn()
            );

            aspect.awaitBothReadAndRelease();

            MvcResult result1 = future1.get(5, TimeUnit.SECONDS);
            MvcResult result2 = future2.get(5, TimeUnit.SECONDS);

            int status1 = result1.getResponse().getStatus();
            int status2 = result2.getResponse().getStatus();

            assertThat(List.of(status1, status2)).containsExactlyInAnyOrder(200, 409);

            MvcResult failedResult = status1 == 409 ? result1 : result2;
            String content = failedResult.getResponse().getContentAsString();

            assertThat(failedResult.getResponse().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            JsonNode jsonNode = objectMapper.readTree(content);
            assertThat(jsonNode.get("type").asText()).isEqualTo("about:blank");
            assertThat(jsonNode.get("title").asText()).isEqualTo("Conflict");
            assertThat(jsonNode.get("status").asInt()).isEqualTo(409);
            assertThat(jsonNode.get("instance").asText()).isEqualTo("/todos/1");

            String successfulTitle = status1 == 200 ? "First Update" : "Second Update";
            mvc.perform(get("/todos/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title").value(successfulTitle));
        } finally {
            aspect.disableSync();
            executor.shutdown();
        }
    }

    @Aspect
    @Component
    static class ConcurrencyTestAspect {
        private volatile CountDownLatch bothReadLatch;
        private volatile CountDownLatch releaseLatch;
        private volatile boolean enabled = false;

        public void enableSync() {
            bothReadLatch = new CountDownLatch(2);
            releaseLatch = new CountDownLatch(1);
            enabled = true;
        }

        public void disableSync() {
            enabled = false;
        }

        @Around("execution(* dev.forge.playground.todo.TodoRepository.findById(..))")
        public Object aroundFindById(ProceedingJoinPoint pjp) throws Throwable {
            Object result = pjp.proceed();
            if (enabled) {
                bothReadLatch.countDown();
                try {
                    releaseLatch.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            return result;
        }

        public void awaitBothReadAndRelease() throws InterruptedException {
            if (enabled) {
                bothReadLatch.await(5, TimeUnit.SECONDS);
                releaseLatch.countDown();
            }
        }
    }
}
