package com.dbu.maintenance.server.controller;

import com.dbu.maintenance.server.service.MaintenanceService;
import com.dbu.maintenance.application.dto.Requests.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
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

    @PostMapping("/admin/technicians")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> createTechnician(@RequestBody CreateTechnician request) {
        return service.createTechnician(request);
    }

    @PutMapping("/admin/technicians/{id}/password")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> resetTechnicianPassword(@PathVariable long id, @RequestBody AdminPasswordReset request) {
        return service.resetTechnicianPassword(id, request);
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

    @GetMapping("/notifications")
    public List<Map<String, Object>> notifications(Authentication a) {
        return service.notifications(a.getName());
    }

    @PostMapping("/notifications/{id}/read")
    public Map<String, Object> markNotificationRead(@PathVariable long id, Authentication a) {
        return service.markNotificationRead(id, a.getName());
    }

    @GetMapping("/requests")
    public List<Map<String, Object>> list(Authentication a) {
        return service.list(a.getName());
    }

    @PostMapping("/requests")
    @PreAuthorize("hasAnyRole('STUDENT','STAFF','ADMIN')")
    public Map<String, Object> create(@RequestBody CreateRequest r, Authentication a) {
        return service.create(r, a.getName());
    }

    @PostMapping("/requests/duplicates")
    @PreAuthorize("hasAnyRole('STUDENT','STAFF','ADMIN')")
    public List<Map<String, Object>> duplicates(@RequestBody DuplicateCheck r, Authentication a) {
        return service.duplicates(r, a.getName());
    }

    @PostMapping(value = "/requests/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('STUDENT','STAFF','ADMIN')")
    public List<Map<String, Object>> uploadPhotos(@PathVariable("id") long id, @RequestParam("files") List<MultipartFile> files, Authentication a) {
        return service.uploadPhotos(id, a.getName(), files);
    }

    @GetMapping("/requests/{id}/photos")
    public List<Map<String, Object>> photos(@PathVariable("id") long id, Authentication a) {
        return service.photoList(id, a.getName());
    }

    @GetMapping("/requests/{id}/photos/{photoId}")
    public ResponseEntity<byte[]> photo(@PathVariable("id") long id, @PathVariable("photoId") long photoId, Authentication a) {
        var photo = service.photo(id, photoId, a.getName());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(photo.contentType)).body(photo.data);
    }

    @GetMapping("/requests/{id}")
    public Map<String, Object> get(@PathVariable("id") long id, Authentication a) {
        return service.get(id, a.getName());
    }

    @GetMapping("/requests/{id}/history")
    public List<Map<String, Object>> history(@PathVariable("id") long id, Authentication a) {
        return service.history(id, a.getName());
    }

    @PostMapping("/requests/{id}/review")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> review(@PathVariable("id") long id, @RequestBody Decision d, Authentication a) {
        return service.approve(id, a.getName(), d.approve(), d.reason());
    }

    @PostMapping("/requests/{id}/review-decision")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> reviewDecision(@PathVariable("id") long id, @RequestBody ReviewDecision d, Authentication a) {
        return service.reviewDecision(id, a.getName(), d);
    }

    @PostMapping("/requests/{id}/information")
    @PreAuthorize("hasAnyRole('STUDENT','STAFF','ADMIN')")
    public Map<String, Object> submitInformation(@PathVariable("id") long id, @RequestBody AdditionalInformation info, Authentication a) {
        return service.submitInformation(id, a.getName(), info);
    }

    @PostMapping("/requests/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> assign(@PathVariable("id") long id, @RequestBody Assignment d, Authentication a) {
        return service.assign(id, a.getName(), d);
    }

    @PostMapping("/requests/{id}/progress")
    public Map<String, Object> progress(@PathVariable("id") long id, @RequestParam("action") String action,
            @RequestBody(required = false) Note n, Authentication a) {
        return service.progress(id, a.getName(), action, n == null ? null : n.text());
    }

    @PostMapping("/requests/{id}/verify")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Map<String, Object> verify(@PathVariable("id") long id, @RequestBody Decision d, Authentication a) {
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
