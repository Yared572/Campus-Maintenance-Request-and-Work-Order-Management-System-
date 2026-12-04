package com.dbu.maintenance.server.controller;
import com.dbu.maintenance.server.service.MaintenanceService;
import com.dbu.maintenance.server.service.PasswordRecoveryService;
import com.dbu.maintenance.application.dto.Requests.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import com.dbu.maintenance.application.dto.Requests.TechnicianAvailabilityUpdate;
@RestController @RequestMapping("/api")
public class ApiController {
 private final MaintenanceService service;
 private final PasswordRecoveryService passwordRecoveryService;
 public ApiController(MaintenanceService s, PasswordRecoveryService recovery){service=s;passwordRecoveryService=recovery;}
 @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP");}
 @PostMapping("/auth/register") public Map<String,Object> register(@RequestBody RegisterUser r){return service.register(r);}
 @PostMapping("/auth/forgot-password")
 public Map<String,Object> forgotPassword(@RequestBody ForgotPasswordRequest r){
     return passwordRecoveryService.requestCode(r);
 }
 @PostMapping("/auth/verify-reset-code")
 public Map<String,Object> verifyResetCode(@RequestBody VerifyResetCodeRequest r){
     return passwordRecoveryService.verifyCode(r);
 }
 @PostMapping("/auth/reset-password")
 public Map<String,Object> resetPassword(@RequestBody ResetPasswordRequest r){
     return passwordRecoveryService.resetPassword(r);
 }
 @GetMapping("/auth/me") public Map<String,Object> me(Authentication a){var u=service.user(a.getName());return Map.of("username",u.username,"fullName",u.fullName,"role",u.role,"email",u.email);}

@GetMapping("/technician/profile")
public Map<String, Object> technicianProfile(Authentication a) {
    return service.technicianProfile(a.getName());
}

@PutMapping("/technician/profile")
public Map<String, Object> updateTechnicianProfile(
        @RequestBody TechnicianProfile profile,
        Authentication a
) {
    return service.updateTechnicianProfile(a.getName(), profile);
}
@GetMapping("/technician/availability")
public Map<String, Object> technicianAvailability(Authentication a) {
    return service.technicianAvailability(a.getName());
}

@PutMapping("/technician/availability")
public Map<String, Object> updateTechnicianAvailability(
        @RequestBody TechnicianAvailabilityUpdate update,
        Authentication a
) {
    return service.updateTechnicianAvailability(a.getName(), update);
}

 @GetMapping("/requests") public List<Map<String,Object>> list(Authentication a){return service.list(a.getName());}
 @PostMapping("/requests") public Map<String,Object> create(@RequestBody CreateRequest r,Authentication a){return service.create(r,a.getName());}
 @GetMapping("/requests/{id}") public Map<String,Object> get(@PathVariable("id") long id,Authentication a){return service.get(id,a.getName());}
 @GetMapping("/requests/{id}/history") public List<Map<String,Object>> history(@PathVariable("id") long id,Authentication a){return service.history(id,a.getName());}
 @PostMapping("/requests/{id}/review") @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')") public Map<String,Object> review(@PathVariable("id") long id,@RequestBody Decision d,Authentication a){return service.approve(id,a.getName(),d.approve(),d.reason());}
 @PostMapping("/requests/{id}/assign") @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')") public Map<String,Object> assign(@PathVariable("id") long id,@RequestBody Assignment d,Authentication a){return service.assign(id,a.getName(),d);}
 @PostMapping("/requests/{id}/progress") public Map<String,Object> progress(@PathVariable("id") long id,@RequestParam("action") String action,@RequestBody(required=false) Note n,Authentication a){return service.progress(id,a.getName(),action,n==null?null:n.text());}
 @PostMapping("/requests/{id}/verify") @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')") public Map<String,Object> verify(@PathVariable("id") long id,@RequestBody Decision d,Authentication a){return service.verify(id,a.getName(),d);}
 @GetMapping("/technicians")
 @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
 public List<Map<String,Object>> technicians(){
     return service.technicians();
 }

 @GetMapping("/technicians/{id}")
 @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
 public Map<String,Object> technicianDetails(@PathVariable("id") long id){
     return service.technicianDetails(id);
 }

 @PutMapping("/technicians/{id}")
 @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
 public Map<String,Object> updateTechnician(
         @PathVariable("id") long id,
         @RequestBody TechnicianManagementUpdate update){
     return service.updateTechnicianManagement(id, update);
 }

 @PutMapping("/technicians/{id}/status")
 @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
 public Map<String,Object> updateTechnicianStatus(
         @PathVariable("id") long id,
         @RequestBody TechnicianStatusUpdate update){
     return service.updateTechnicianStatus(id, update);
 }
 @GetMapping("/reports/summary") @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')") public Map<String,Object> report(){return service.report();}
}
