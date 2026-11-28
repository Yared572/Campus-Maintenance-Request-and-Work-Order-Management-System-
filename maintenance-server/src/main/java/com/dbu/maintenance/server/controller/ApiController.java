package com.dbu.maintenance.server.controller;

import com.dbu.maintenance.server.service.MaintenanceService;
import com.dbu.maintenance.application.dto.Requests.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final MaintenanceService service;

    public ApiController(MaintenanceService s) {
        service = s;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @PostMapping("/auth/register")
    public Map<String, Object> register(@RequestBody RegisterUser r) {
        return service.register(r);
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody LoginUser r) {
        return service.login(r);
    }

    @PostMapping("/auth/password")
    public Map<String, String> changePassword(@RequestBody PasswordChange request, Authentication authentication) {
        service.changePassword(authentication.getName(), request);
        return Map.of("message", "Password changed successfully");
    }

    @PostMapping("/auth/password-reset/request")
    public Map<String, String> requestPasswordReset(@RequestBody PasswordResetRequest request) {
        service.requestPasswordReset(request);
        return Map.of("message", "If that username belongs to an account, a reset code has been issued. For local development, check the server console.");
    }

    @PostMapping("/auth/password-reset/confirm")
    public Map<String, String> confirmPasswordReset(@RequestBody PasswordResetConfirm request) {
        service.confirmPasswordReset(request);
        return Map.of("message", "Password reset successfully. You can now sign in with your new password.");
    }

    @PostMapping("/auth/logout")
    public Map<String, String> logout() {
        return Map.of("message", "Signed out");
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(Authentication a) {
        var u = service.user(a.getName());
        return Map.of("username", u.username, "fullName", u.fullName, "role", u.role, "email", u.email);
    }

    @GetMapping("/requests")
    public List<Map<String, Object>> list(Authentication a) {
        return service.list(a.getName());
    }

    @PostMapping("/requests")
    public Map<String, Object> create(@RequestBody CreateRequest r, Authentication a) {
        return service.create(r, a.getName());
    }

    @GetMapping("/requests/{id}")
    public Map<String, Object> get(@PathVariable long id, Authentication a) {
        return service.get(id, a.getName());
    }

    @GetMapping("/requests/{id}/history")
    public List<Map<String, Object>> history(@PathVariable long id, Authentication a) {
        return service.history(id, a.getName());
    }

    @PostMapping("/requests/{id}/review")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> review(@PathVariable long id, @RequestBody Decision d, Authentication a) {
        return service.approve(id, a.getName(), d.approve(), d.reason());
    }

    @PostMapping("/requests/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> assign(@PathVariable long id, @RequestBody Assignment d, Authentication a) {
        return service.assign(id, a.getName(), d);
    }

    @PostMapping("/requests/{id}/progress")
    public Map<String, Object> progress(@PathVariable long id, @RequestParam String action,
            @RequestBody(required = false) Note n, Authentication a) {
        return service.progress(id, a.getName(), action, n == null ? null : n.text());
    }

    @PostMapping("/requests/{id}/verify")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> verify(@PathVariable long id, @RequestBody Decision d, Authentication a) {
        return service.verify(id, a.getName(), d);
    }

    @GetMapping("/technicians")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public List<Map<String, Object>> technicians() {
        return service.technicians();
    }

    @GetMapping("/reports/summary")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> report() {
        return service.report();
    }
}
