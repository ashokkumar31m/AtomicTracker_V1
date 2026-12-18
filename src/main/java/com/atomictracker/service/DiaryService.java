package com.atomictracker.service;

import com.atomictracker.config.UserTime;

import com.atomictracker.dto.Dtos.*;
import com.atomictracker.model.DiaryEntry;
import com.atomictracker.model.AppUser;
import com.atomictracker.repository.DiaryRepository;
import com.atomictracker.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** One diary entry per user per day. Saving an empty entry removes it. */
@Service
@RequiredArgsConstructor
@Transactional
public class DiaryService {
    private final DiaryRepository diary;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public DiaryContent get(Long uid, LocalDate date) {
        String c = diary.findByUserIdAndEntryDate(uid, date).map(DiaryEntry::getContent).orElse("");
        return new DiaryContent(date.toString(), c);
    }

    public DiaryContent save(Long uid, LocalDate date, String content) {
        String text = content == null ? "" : content;
        var existing = diary.findByUserIdAndEntryDate(uid, date);
        if (text.isBlank()) {
            existing.ifPresent(diary::delete);
            return new DiaryContent(date.toString(), "");
        }
        DiaryEntry e = existing.orElseGet(() -> {
            DiaryEntry n = new DiaryEntry();
            n.setUser(users.getReferenceById(uid));
            n.setEntryDate(date);
            return n;
        });
        e.setContent(text);
        e.setUpdatedAt(UserTime.now());
        diary.save(e);
        return new DiaryContent(date.toString(), text);
    }

    @Transactional(readOnly = true)
    public boolean lockEnabled(Long uid) {
        return users.findById(uid).map(AppUser::getDiaryLock).orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean passwordOk(Long uid, String password) {
        return users.findById(uid).map(u -> encoder.matches(password, u.getPasswordHash())).orElse(false);
    }

    public void setLock(Long uid, boolean on) {
        users.findById(uid).ifPresent(u -> u.setDiaryLock(on));
    }

    /** Most recent entries (newest first) for the side list. */
    @Transactional(readOnly = true)
    public List<DiaryItem> list(Long uid) {
        return diary.findTop365ByUserIdOrderByEntryDateDesc(uid).stream().map(e -> {
            String flat = e.getContent().replaceAll("\\s+", " ").trim();
            String preview = flat.length() > 90 ? flat.substring(0, 90) + "…" : flat;
            int words = flat.isEmpty() ? 0 : flat.split(" ").length;
            return new DiaryItem(e.getEntryDate().toString(), preview, words);
        }).toList();
    }
}
