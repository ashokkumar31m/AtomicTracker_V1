package com.atomictracker.config;

import com.atomictracker.model.AppUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

/** Spring Security principal that also carries our user id. */
public class UserPrincipal extends User {
    private final Long id;

    public UserPrincipal(AppUser u) {
        super(u.getUsername(), u.getPasswordHash(), List.of(new SimpleGrantedAuthority("ROLE_USER")));
        this.id = u.getId();
    }

    public Long getId() { return id; }
}
