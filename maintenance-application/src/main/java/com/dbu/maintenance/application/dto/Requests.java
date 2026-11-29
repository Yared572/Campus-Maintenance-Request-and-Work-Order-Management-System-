package com.dbu.maintenance.application.dto;
import com.dbu.maintenance.domain.enums.PriorityLevel;
import java.util.List;
public final class Requests {
 private Requests() {}
 public record RegisterUser(String username,String email,String password,String fullName,String role) {}
 public record LoginUser(String usernameOrEmail,String password) {}
 public record PasswordChange(String currentPassword,String newPassword) {}
 public record PasswordResetRequest(String username) {}
 public record PasswordResetConfirm(String username,String code,String newPassword) {}
 public record CreateRequest(String title,String description,String category,String building,String room,PriorityLevel priority) {}
 public record ReviewDecision(String action,String reason) {}
 public record AdditionalInformation(String text) {}
 public record DuplicateCheck(String title,String category,String building,String room) {}
 public record Assignment(Long technicianId,String instructions) {}
 public record CreateTechnician(String username,String email,String password,String fullName,List<String> skills) {}
 public record AdminPasswordReset(String newPassword) {}
 public record Note(String text) {}
 public record Decision(boolean approve,String reason) {}
}
