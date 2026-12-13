package com.atomictracker.service;

import com.atomictracker.dto.Dtos.*;
import com.atomictracker.model.Todo;
import com.atomictracker.repository.TodoRepository;
import com.atomictracker.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class TodoService {
    private final TodoRepository todos;
    private final UserRepository users;

    /**
     * recommended = open tasks that were due before today and not ignored today
     * open        = all other open tasks
     * completed   = the 20 most recently completed
     */
    @Transactional(readOnly = true)
    public TodoList list(Long uid, LocalDate today) {
        List<TodoView> recommended = new ArrayList<>();
        List<TodoView> open = new ArrayList<>();
        for (Todo t : todos.findByUserIdAndCompletedFalseOrderByDueDateAscIdAsc(uid)) {
            boolean overdue = t.getDueDate() != null && t.getDueDate().isBefore(today);
            (overdue && !today.equals(t.getIgnoredOn()) ? recommended : open).add(view(t));
        }
        List<TodoView> done = todos.findTop20ByUserIdAndCompletedTrueOrderByCompletedAtDesc(uid).stream().map(this::view).toList();
        return new TodoList(recommended, open, done);
    }

    public TodoView create(Long uid, TodoRequest r) {
        Todo t = new Todo();
        t.setUser(users.getReferenceById(uid));
        apply(t, r);
        return view(todos.save(t));
    }

    public TodoView update(Long uid, Long id, TodoRequest r) {
        Todo t = owned(uid, id);
        apply(t, r);
        return view(t);
    }

    public ToggleResult toggle(Long uid, Long id) {
        Todo t = owned(uid, id);
        t.setCompleted(!t.isCompleted());
        t.setCompletedAt(t.isCompleted() ? LocalDateTime.now() : null);
        return new ToggleResult(t.isCompleted());
    }

    public TodoView reschedule(Long uid, Long id, LocalDate date) {
        Todo t = owned(uid, id);
        t.setDueDate(date);
        t.setIgnoredOn(null);
        return view(t);
    }

    /** Hide from "Recommended" for the rest of today (task stays in the open list). */
    public void ignore(Long uid, Long id, LocalDate today) {
        owned(uid, id).setIgnoredOn(today);
    }

    public void delete(Long uid, Long id) {
        todos.delete(owned(uid, id));
    }

    private Todo owned(Long uid, Long id) {
        return todos.findByIdAndUserId(id, uid).orElseThrow(() -> new NoSuchElementException("Task not found"));
    }

    /** Tasks whose reminder time has arrived and that were not shown yet. Marks them as shown. */
    public List<TodoView> dueReminders(Long uid, LocalDateTime now) {
        List<TodoView> out = new ArrayList<>();
        for (Todo t : todos.findByUserIdAndCompletedFalseAndRemindAtLessThanEqual(uid, now)) {
            if (!Boolean.TRUE.equals(t.getReminderDone())) {
                t.setReminderDone(true);
                out.add(view(t));
            }
        }
        return out;
    }

    private static void apply(Todo t, TodoRequest r) {
        if (!Objects.equals(t.getRemindAt(), r.remindAt())) t.setReminderDone(false);
        t.setRemindAt(r.remindAt());
        t.setTitle(r.title().trim());
        t.setNotes(r.notes() == null || r.notes().isBlank() ? null : r.notes().trim());
        t.setDueDate(r.dueDate());
    }

    private TodoView view(Todo t) {
        return new TodoView(t.getId(), t.getTitle(), t.getNotes(), t.getDueDate(), t.getRemindAt(), t.isCompleted());
    }
}
