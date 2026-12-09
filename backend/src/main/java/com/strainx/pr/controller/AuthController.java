package com.strainx.pr.controller;

import com.strainx.pr.dto.LoginRequest;
import com.strainx.pr.dto.UserResponse;
import com.strainx.pr.model.Entities.AppUser;
import com.strainx.pr.repository.AppUserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final SecurityContextRepository contextRepo;
    private final AppUserRepository userRepo;

    public AuthController(AuthenticationManager authManager,
                          SecurityContextRepository contextRepo,
                          AppUserRepository userRepo) {
        this.authManager = authManager;
        this.contextRepo = contextRepo;
        this.userRepo = userRepo;
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@RequestBody LoginRequest body,
                                              HttpServletRequest request,
                                              HttpServletResponse response) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(body.email(), body.password())
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contextRepo.saveContext(context, request, response);

        AppUser user = userRepo.findByEmail(body.email()).orElseThrow();
        return ResponseEntity.ok(new UserResponse(user.getId(), user.getFullName(), user.getRole()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(Authentication auth) {
        AppUser user = userRepo.findByEmail(auth.getName()).orElseThrow();
        return ResponseEntity.ok(new UserResponse(user.getId(), user.getFullName(), user.getRole()));
    }
}
