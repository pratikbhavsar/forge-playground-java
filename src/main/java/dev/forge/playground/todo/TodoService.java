package dev.forge.playground.todo;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class TodoService {

    private static final int MAX_PAGE_SIZE = 100;

    private final TodoRepository repository;

    public TodoService(TodoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Todo> findAll() {
        return repository.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public Page<Todo> findPaged(int page, int size, String q, Boolean done, String sort) {
        int effectiveSize = Math.min(size, MAX_PAGE_SIZE);
        boolean sortByPriority = "priority".equals(sort);
        boolean sortByTitle = "title".equals(sort);

        String pattern = null;
        if (q != null && !q.isBlank()) {
            String escaped = q.replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            pattern = "%" + escaped + "%";
        }

        if (sortByPriority) {
            return repository.findPagedOrderByPriority(pattern, done, PageRequest.of(page, effectiveSize));
        }
        if (sortByTitle) {
            return repository.findPagedOrderByTitle(pattern, done, PageRequest.of(page, effectiveSize));
        }
        return repository.findPaged(pattern, done, PageRequest.of(page, effectiveSize, Sort.by("id")));
    }

    @Transactional(readOnly = true)
    public long count(String q, Boolean done) {
        String pattern = null;
        if (q != null && !q.isBlank()) {
            String escaped = q.replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
            pattern = "%" + escaped + "%";
        }
        return repository.countFiltered(pattern, done);
    }

    @Transactional(readOnly = true)
    public Todo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Todo not found"));
    }

    public Todo create(TodoRequest request) {
        return repository.save(new Todo(request.title(), request.done(), request.priority()));
    }

    public Todo update(Long id, String ifMatch, TodoRequest request) {
        Todo todo = findById(id);
        validateIfMatch(ifMatch, todo);

        todo.setTitle(request.title());
        todo.setDone(request.done());
        todo.setPriority(request.priority());
        return repository.saveAndFlush(todo);
    }

    public Todo patch(Long id, String ifMatch, TodoPatchRequest request) {
        Todo todo = findById(id);
        validateIfMatch(ifMatch, todo);

        if (request.title() != null) {
            todo.setTitle(request.title());
        }
        if (request.done() != null) {
            todo.setDone(request.done());
        }
        if (request.priority() != null) {
            todo.setPriority(request.priority());
        }

        return repository.saveAndFlush(todo);
    }

    private void validateIfMatch(String ifMatch, Todo todo) {
        if (ifMatch != null && !ifMatch.isBlank()) {
            String cleanIfMatch = ifMatch.replace("\"", "").trim();
            if (!cleanIfMatch.equals(String.valueOf(todo.getVersion()))) {
                throw new ResponseStatusException(HttpStatus.PRECONDITION_FAILED, "Precondition failed");
            }
        }
    }

    public void delete(Long id) {
        Todo todo = findById(id);
        repository.delete(todo);
    }
}
