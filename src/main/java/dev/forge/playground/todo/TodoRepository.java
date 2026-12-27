package dev.forge.playground.todo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    @Query("SELECT t FROM Todo t WHERE LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\'")
    Page<Todo> findByTitleContainingIgnoreCase(@Param("q") String q, Pageable pageable);

    @Query(value = "SELECT t FROM Todo t ORDER BY CASE t.priority WHEN dev.forge.playground.todo.Priority.HIGH THEN 1 WHEN dev.forge.playground.todo.Priority.MEDIUM THEN 2 WHEN dev.forge.playground.todo.Priority.LOW THEN 3 ELSE 4 END, t.id ASC",
           countQuery = "SELECT count(t) FROM Todo t")
    Page<Todo> findAllOrderByPriority(Pageable pageable);

    @Query(value = "SELECT t FROM Todo t WHERE LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\' ORDER BY CASE t.priority WHEN dev.forge.playground.todo.Priority.HIGH THEN 1 WHEN dev.forge.playground.todo.Priority.MEDIUM THEN 2 WHEN dev.forge.playground.todo.Priority.LOW THEN 3 ELSE 4 END, t.id ASC",
           countQuery = "SELECT count(t) FROM Todo t WHERE LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\'")
    Page<Todo> findByTitleContainingIgnoreCaseOrderByPriority(@Param("q") String q, Pageable pageable);
}
