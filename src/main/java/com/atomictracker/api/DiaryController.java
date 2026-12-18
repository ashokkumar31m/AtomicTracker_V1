package com.atomictracker.api;

import com.atomictracker.config.UserPrincipal;
import com.atomictracker.dto.Dtos.*;
import com.atomictracker.service.DiaryService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

/**
 * Diary endpoints. When the user has turned on the diary lock, every call is refused (403)
 * until the account password was re-entered in this session (/unlock). The unlock expires
 * after 30 idle minutes, and the UI re-locks it as soon as you leave the Diary screen.
 */
@RestController
@RequestMapping("/api/diary")
@RequiredArgsConstructor
public class DiaryController {
    private static final String KEY = "diaryUnlockedAt";
    private static final long IDLE_MS = 30 * 60 * 1000L;

    private final DiaryService service;

    private static boolean unlocked(HttpSession s) {
        Object v = s.getAttribute(KEY);
        return v instanceof Long t && System.currentTimeMillis() - t < IDLE_MS;
    }

    private void guard(Long uid, HttpSession s) {
        if (service.lockEnabled(uid)) {
            if (!unlocked(s)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Diary is locked");
            s.setAttribute(KEY, System.currentTimeMillis());   // sliding idle timeout
        }
    }

    @GetMapping
    public DiaryContent get(@AuthenticationPrincipal UserPrincipal me, HttpSession session,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        guard(me.getId(), session);
        return service.get(me.getId(), date);
    }

    @PutMapping
    public DiaryContent save(@AuthenticationPrincipal UserPrincipal me, HttpSession session,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @Valid @RequestBody DiaryRequest r) {
        guard(me.getId(), session);
        return service.save(me.getId(), date, r.content());
    }

    @GetMapping("/list")
    public List<DiaryItem> list(@AuthenticationPrincipal UserPrincipal me, HttpSession session) {
        guard(me.getId(), session);
        return service.list(me.getId());
    }

    // ── lock ──
    @GetMapping("/lock")
    public LockStatus status(@AuthenticationPrincipal UserPrincipal me, HttpSession session) {
        boolean on = service.lockEnabled(me.getId());
        return new LockStatus(on, !on || unlocked(session));
    }

    @PostMapping("/unlock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlock(@AuthenticationPrincipal UserPrincipal me, HttpSession session, @Valid @RequestBody PasswordRequest r) {
        if (!service.passwordOk(me.getId(), r.password())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Wrong password");
        session.setAttribute(KEY, System.currentTimeMillis());
    }

    @PostMapping("/relock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void relock(HttpSession session) {
        session.removeAttribute(KEY);
    }

    /** Turn the lock on/off. Always needs the account password. */
    @PutMapping("/lock-setting")
    public LockStatus setting(@AuthenticationPrincipal UserPrincipal me, HttpSession session, @Valid @RequestBody LockSetting r) {
        if (!service.passwordOk(me.getId(), r.password())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Wrong password");
        service.setLock(me.getId(), r.enabled());
        session.removeAttribute(KEY);
        return new LockStatus(r.enabled(), !r.enabled());
    }
}
