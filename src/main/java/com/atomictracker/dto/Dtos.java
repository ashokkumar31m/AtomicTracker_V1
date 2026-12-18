package com.atomictracker.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** All request/response shapes in one place. */
public final class Dtos {
    private Dtos() {}

    // ── auth
    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 30) @Pattern(regexp = "[A-Za-z0-9_.-]+", message = "Username may contain letters, numbers, . _ - only") String username,
            @NotBlank @Size(min = 6, max = 100, message = "Password must be at least 6 characters") String password) {}
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record UserView(String username) {}

    // ── habits
    public record HabitRequest(
            @NotBlank(message = "Habit name is required") @Size(max = 120) String name,
            @Size(max = 500) String description,
            @Size(max = 50) String category) {}
    public record HabitView(Long id, String name, String description, String category, boolean done) {}
    public record MonthView(long totalHabits, Map<String, Integer> completed) {}
    public record ToggleResult(boolean done) {}
    public record HabitStat(Long id, String name, String category, int doneDays, int totalDays, int percent) {}
    public record DayStat(String date, int done, int total, int percent) {}
    public record DashboardView(long todayDone, long totalHabits, int todayPercent, int weeklyPercent, int weeklyDelta,
                                int streak, long healthDone, long healthTotal, int healthPercent) {}

    // ── goals
    public record GoalRequest(
            @NotBlank(message = "Goal name is required") @Size(max = 120) String name,
            @Size(max = 500) String description,
            LocalDate targetDate,
            @Min(1) @Max(100) Integer weeklyTarget,
            List<Long> habitIds) {}
    public record HabitRef(Long id, String name, boolean doneToday, int days7) {}
    public record GoalView(Long id, String name, String description, LocalDate targetDate, Integer daysLeft,
                           boolean achieved, LocalDate achievedOn, Integer weeklyTarget, int weeklyCount,
                           int doneCount, int totalCount, int percent, int weekPercent, int prevWeekPercent,
                           int streak, String status, String focusHabit, int focusDays,
                           List<DayStat> last7, List<HabitRef> habits,
                           List<MilestoneView> milestones, int milestonesDone, int milestonesTotal, int milestonePercent,
                           String pace, int paceDiff) {}
    public record MilestoneRequest(
            @NotBlank(message = "Milestone title is required") @Size(max = 200) String title,
            LocalDate dueDate) {}
    public record MilestoneView(Long id, String title, LocalDate dueDate, LocalDate doneOn, boolean overdue) {}

    // ── health
    public record NameRequest(@NotBlank(message = "Name is required") @Size(max = 120) String name) {}
    public record ActivityRequest(
            @NotBlank(message = "Name is required") @Size(max = 120) String name,
            @Size(max = 10) String icon,
            @Size(max = 30) String unit,
            @DecimalMin(value = "0.1", message = "Goal must be at least 0.1") @DecimalMax("100000") Double goal,
            @DecimalMin(value = "0.1", message = "Step must be at least 0.1") @DecimalMax("100000") Double step) {}
    public record ValueRequest(@NotNull(message = "Value required") @DecimalMin("0") @DecimalMax("100000") Double value) {}
    public record ActivityView(Long id, String name, String icon, String unit, double goal, double step,
                               double value, boolean done, int percent) {}
    public record ActivityStat(Long id, String name, String icon, String unit, double goal, double avg,
                               int doneDays, int totalDays, int percent) {}
    public record HealthStats(List<DayStat> days, List<ActivityStat> activities, int overallPercent) {}

    // ── todos
    public record TodoRequest(
            @NotBlank(message = "Title is required") @Size(max = 200) String title,
            @Size(max = 1000) String notes,
            LocalDate dueDate,
            LocalDateTime remindAt,
            LocalDate planDate) {}
    public record RescheduleRequest(@NotNull LocalDate dueDate) {}
    public record TodoView(Long id, String title, String notes, LocalDate dueDate, LocalDateTime remindAt, boolean completed, LocalDate day) {}
    public record TodoList(List<TodoView> tasks, List<TodoView> completed, List<TodoView> suggestions) {}

    // ── diary
    public record DiaryRequest(@Size(max = 200000, message = "Entry is too long") String content) {}
    public record DiaryContent(String date, String content) {}
    public record DiaryItem(String date, String preview, int words) {}
    public record LockStatus(boolean enabled, boolean unlocked) {}
    public record PasswordRequest(@NotBlank(message = "Enter your password") String password) {}
    public record LockSetting(boolean enabled, @NotBlank(message = "Enter your password") String password) {}
}
