package com.driveeasy.crfms.user;

import com.driveeasy.crfms.user.UserDtos.CreateUserRequest;
import com.driveeasy.crfms.user.UserDtos.UpdateUserRequest;
import com.driveeasy.crfms.user.UserDtos.UserView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Requirement 2: the admin manages user accounts of every role. */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminController {
    private final UserService userService;

    public UserAdminController(UserService userService) { this.userService = userService; }

    @GetMapping
    public List<UserView> list(@RequestParam(required = false) String role) {
        return userService.listAll().stream()
                .filter(u -> role == null || role.isBlank() || u.getRole().name().equalsIgnoreCase(role))
                .map(UserView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@Valid @RequestBody CreateUserRequest r) {
        return UserView.of(userService.createUser(r));
    }

    @PutMapping("/{id}")
    public UserView update(@PathVariable Long id, @RequestBody UpdateUserRequest r, @AuthenticationPrincipal AppUserDetails me) {
        return UserView.of(userService.update(id, r, me.getId()));
    }
}
