
package com.dbu.maintenance.application.dto;

import com.dbu.maintenance.domain.enums.PriorityLevel;

public final class Requests {

    private Requests() {}

    public record RegisterUser(
        String username,
        String email,
        String password,
        String fullName,
        String role,
        String institutionalId,
        String department,
        String year,
        String buildingNumber,
        String phoneNumber
) {}

    public record CreateRequest(
            String title,
            String description,
            String category,
            String building,
            String room,
            PriorityLevel priority
    ) {}

    public record Assignment(Long technicianId, String instructions) {}

    public record ReassignAssignment(
            Long technicianId,
            String reason,
            String instructions
    ) {}

    public record Note(String text) {}

    public record Decision(boolean approve, String reason) {}
public record TechnicianManagementUpdate(
        String fullName,
        String email,
        String phoneNumber,
        String specialization,
        String skills,
        String qualifications,
        String experience
) {}

    public record TechnicianStatusUpdate(boolean active) {}

  public record TechnicianProfile(
        String fullName,
        String phoneNumber,
        String specialization,
        String skills,
        String qualifications,
        String experience
) {}
public record TechnicianAvailabilityUpdate(
        String availabilityStatus,
        String workingDays,
        String workStartTime,
        String workEndTime
) {}

    public record UserManagementUpdate(
            String fullName,
            String email,
            String role,
            boolean active
    ) {}

    public record BuildingInput(
        String buildingNumber,
        String name,
        String location,
        String description,
        boolean active
) {}

    public record CategoryInput(
            String name,
            String description,
            PriorityLevel defaultPriority,
            boolean active
    ) {}

   public record NotificationInput(
        Long recipientId,
        String recipientUsername,
        String title,
        String message,
        String type
) {}
    public record SystemSettingInput(
            String value,
            String description
    ) {}

    public record RequestManagementUpdate(
            String title,
            String description,
            String category,
            String building,
            String room,
            PriorityLevel priority
    ) {}

    public record EmergencyPriorityUpdate(
            boolean emergency,
            String reason
    ) {}
    public record DueDateUpdate(
        java.time.Instant dueAt
) {}
public record AdminPasswordReset(String newPassword) {}

    public record ForgotPasswordRequest(String email) {}

    public record VerifyResetCodeRequest(
            String email,
            String code
    ) {}

    public record ResetPasswordRequest(
        String email,
        String resetToken,
        String newPassword
) {}
}
