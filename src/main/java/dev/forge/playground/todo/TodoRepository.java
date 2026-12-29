package dev.forge.playground.todo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    @Query(value = "SELECT t FROM Todo t WHERE (:done IS NULL OR t.done = :done) AND (:q IS NULL OR LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\')",
           countQuery = "SELECT count(t) FROM Todo t WHERE (:done IS NULL OR t.done = :done) AND (:q IS NULL OR LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\')")
    Page<Todo> findPaged(@Param("q") String q, @Param("done") Boolean done, Pageable pageable);

    @Query(value = "SELECT t FROM Todo t WHERE (:done IS NULL OR t.done = :done) AND (:q IS NULL OR LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\') ORDER BY CASE t.priority WHEN dev.forge.playground.todo.Priority.HIGH THEN 1 WHEN dev.forge.playground.todo.Priority.MEDIUM THEN 2 WHEN dev.forge.playground.todo.Priority.LOW THEN 3 ELSE 4 END, t.id ASC",
           countQuery = "SELECT count(t) FROM Todo t WHERE (:done IS NULL OR t.done = :done) AND (:q IS NULL OR LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\')")
    Page<Todo> findPagedOrderByPriority(@Param("q") String q, @Param("done") Boolean done, Pageable pageable);

    @Query(value = "SELECT t FROM Todo t WHERE (:done IS NULL OR t.done = :done) AND (:q IS NULL OR LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\') ORDER BY LOWER(t.title) ASC, t.id ASC",
           countQuery = "SELECT count(t) FROM Todo t WHERE (:done IS NULL OR t.done = :done) AND (:q IS NULL OR LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\')")
    Page<Todo> findPagedOrderByTitle(@Param("q") String q, @Param("done") Boolean done, Pageable pageable);

    @Query(value = "SELECT COUNT(t) FROM Todo t WHERE (:done IS NULL OR t.done = :done) AND (:q IS NULL OR LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\')")
    long countFiltered(@Param("q") String q, @Param("done") Boolean done);
}
