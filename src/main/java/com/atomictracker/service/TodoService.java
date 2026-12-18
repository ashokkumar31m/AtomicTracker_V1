package com.atomictracker.service;

import com.atomictracker.config.UserTime;

import com.atomictracker.dto.Dtos.*;
import com.atomictracker.model.Todo;
import com.atomictracker.repository.TodoRepository;
import com.atomictracker.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Day-based to-do list. A task belongs to the day it is due (or, with no due date, the day it was created).
 *  - tasks:       open tasks that belong to the selected day
 *  - completed:   tasks completed on the selected day
 *  - suggestions: (today only) unfinished tasks from earlier days, to add to today or dismiss
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TodoService {
    private final TodoRepository todos;
    private final UserRepository users;

    private static LocalDate dayOf(Todo t) {
        if (t.getDueDate() != null) return t.getDueDate();
        return t.getPlanDate() != null ? t.getPlanDate() : t.getCreatedAt().toLocalDate();
    }

    @Transactional(readOnly = true)
    public TodoList list(Long uid, LocalDate date, LocalDate today) {
        List<TodoView> tasks = new ArrayList<>(), suggestions = new ArrayList<>();
        for (Todo t : todos.findByUserIdAndCompletedFalseOrderByDueDateAscIdAsc(uid)) {
            LocalDate day = dayOf(t);
            if (day.equals(date)) tasks.add(view(t));
            else if (date.equals(today) && day.isBefore(today) && t.getIgnoredOn() == null) suggestions.add(view(t));
        }
        suggestions.sort(Comparator.comparing(TodoView::day));
        List<TodoView> done = todos.findByUserIdAndCompletedTrueAndCompletedAtBetween(uid, date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream().sorted(Comparator.comparing(Todo::getCompletedAt)).map(this::view).toList();
        return new TodoList(tasks, done, suggestions);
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

    /** Complete / re-open. Completing while viewing a past day records the completion on that day. */
    public ToggleResult toggle(Long uid, Long id, LocalDate date) {
        Todo t = owned(uid, id);
        t.setCompleted(!t.isCompleted());
        if (t.isCompleted()) {
            // record the completion on the day the user is looking at (client date), so server timezone does not matter
            t.setCompletedAt(date != null ? date.atTime(UserTime.time()) : UserTime.now());
        } else {
            t.setCompletedAt(null);
        }
        return new ToggleResult(t.isCompleted());
    }

    /** "Add to today": moves the task to the given day. */
    public TodoView reschedule(Long uid, Long id, LocalDate date) {
        Todo t = owned(uid, id);
        t.setDueDate(date);
        t.setIgnoredOn(null);
        return view(t);
    }

    /** Dismiss from the suggestions (the task stays on its own day). */
    public void ignore(Long uid, Long id, LocalDate today) {
        owned(uid, id).setIgnoredOn(today);
    }

    public void delete(Long uid, Long id) {
        todos.delete(owned(uid, id));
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

    private Todo owned(Long uid, Long id) {
        return todos.findByIdAndUserId(id, uid).orElseThrow(() -> new NoSuchElementException("Task not found"));
    }

    private static void apply(Todo t, TodoRequest r) {
        if (r.planDate() != null && t.getPlanDate() == null) t.setPlanDate(r.planDate());
        if (!Objects.equals(t.getRemindAt(), r.remindAt())) t.setReminderDone(false);
        t.setRemindAt(r.remindAt());
        t.setTitle(r.title().trim());
        t.setNotes(r.notes() == null || r.notes().isBlank() ? null : r.notes().trim());
        t.setDueDate(r.dueDate());
    }

    private TodoView view(Todo t) {
        return new TodoView(t.getId(), t.getTitle(), t.getNotes(), t.getDueDate(), t.getRemindAt(), t.isCompleted(), dayOf(t));
    }
}
