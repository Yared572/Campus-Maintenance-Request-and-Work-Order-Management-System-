package com.dbu.maintenance.application.dto;
import com.dbu.maintenance.domain.enums.PriorityLevel;
public final class Requests {
 private Requests() {}
 public record RegisterUser(String username,String email,String password,String fullName,String role) {}
 public record CreateRequest(String title,String description,String category,String building,String room,PriorityLevel priority) {}
 public record Assignment(Long technicianId,String instructions) {}
 public record Note(String text) {}
 public record Decision(boolean approve,String reason) {}
}
