package dev.forge.playground.todo;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    @Query("SELECT t FROM Todo t WHERE LOWER(t.title) LIKE LOWER(:q) ESCAPE '\\'")
    Page<Todo> findByTitleContainingIgnoreCase(@Param("q") String q, Pageable pageable);
}
