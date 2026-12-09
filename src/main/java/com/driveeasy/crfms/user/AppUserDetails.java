package com.driveeasy.crfms.user;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/** What Spring Security keeps in the session: only the data needed to authorise a request. */
public class AppUserDetails implements UserDetails, Serializable {
    private final Long id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final boolean active;
    private final Long branchId;

    public AppUserDetails(Long id, String name, String email, String passwordHash, Role role, boolean active, Long branchId) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = active;
        this.branchId = branchId;
    }

    public static AppUserDetails of(User u) {
        Long branchId = null;
        if (u instanceof BranchStaff s && s.getBranch() != null) {
            branchId = s.getBranch().getId();
        }
        return new AppUserDetails(u.getId(), u.getName(), u.getEmail(), u.getPasswordHash(), u.getRole(), u.isActive(), branchId);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Role getRole() { return role; }
    public Long getBranchId() { return branchId; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(new SimpleGrantedAuthority("ROLE_" + role.name())); }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isEnabled() { return active; }
}
