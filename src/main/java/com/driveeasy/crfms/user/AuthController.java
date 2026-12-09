package com.driveeasy.crfms.user;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.user.UserDtos.LoginRequest;
import com.driveeasy.crfms.user.UserDtos.SignupRequest;
import com.driveeasy.crfms.user.UserDtos.UserView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Requirement 1: sign up, login, current user. Logout is handled by Spring Security (POST /api/auth/logout). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserRepository users;
    private final UserService userService;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    public AuthController(AuthenticationManager authenticationManager, UserRepository users, UserService userService) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.userService = userService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView signup(@Valid @RequestBody SignupRequest r) {
        return UserView.of(userService.signup(r));
    }

    @PostMapping("/login")
    public UserView login(@Valid @RequestBody LoginRequest r, HttpServletRequest request, HttpServletResponse response) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(r.email().trim(), r.password()));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            contextRepository.saveContext(context, request, response);
            AppUserDetails me = (AppUserDetails) auth.getPrincipal();
            return UserView.of(users.findById(me.getId()).orElseThrow());
        } catch (DisabledException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "This account has been disabled. Contact the admin.");
        } catch (AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal AppUserDetails me) {
        if (me == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Not logged in"));
        return ResponseEntity.ok(UserView.of(users.findById(me.getId()).orElseThrow()));
    }
}
