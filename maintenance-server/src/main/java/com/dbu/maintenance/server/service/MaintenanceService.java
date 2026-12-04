package com.dbu.maintenance.server.service;
import com.dbu.maintenance.server.persistence.*;
import com.dbu.maintenance.application.dto.Requests.*;
import com.dbu.maintenance.domain.enums.*;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.time.LocalTime;
import java.util.*;

@Service @Transactional
public class MaintenanceService {
 private final UserRepository users; private final RequestRepository requests; private final HistoryRepository history; private final PasswordEncoder encoder;
 public MaintenanceService(UserRepository u,RequestRepository r,HistoryRepository h,PasswordEncoder e){users=u;requests=r;history=h;encoder=e;}
  public Map<String,Object> register(RegisterUser in) {
      String username = in.username() == null ? "" : in.username().trim();
      String email = in.email() == null ? "" : in.email().trim();
      String fullName = in.fullName() == null ? "" : in.fullName().trim();
      String password = in.password();

      if (username.isBlank() || email.isBlank() || fullName.isBlank()
              || password == null || password.length() < 8) {
          throw bad("Username, email, name and password (8+ characters) are required");
      }

      String roleText = in.role() == null || in.role().isBlank()
              ? "STUDENT"
              : in.role().trim().toUpperCase(Locale.ROOT);

      UserRole role;
      try {
          role = UserRole.valueOf(roleText);
      } catch (IllegalArgumentException e) {
          throw new ResponseStatusException(
                  HttpStatus.BAD_REQUEST, "Invalid registration role");
      }

      if (role != UserRole.STUDENT && role != UserRole.STAFF) {
          throw new ResponseStatusException(
                  HttpStatus.FORBIDDEN,
                  "Public registration is limited to student and staff accounts");
      }

      if (users.existsByUsername(username) || users.existsByEmail(email)) {
          throw new ResponseStatusException(
                  HttpStatus.CONFLICT, "Username or email already exists");
      }

      UserEntity user = new UserEntity(
              username,
              email,
              encoder.encode(password),
              fullName,
              role
      );

      user.institutionalId = in.institutionalId() == null
              || in.institutionalId().isBlank() ? null : in.institutionalId().trim();

      user.department = in.department() == null
              || in.department().isBlank() ? null : in.department().trim();

      user.year = in.year() == null
              || in.year().isBlank() ? null : in.year().trim();

      user.buildingNumber = in.buildingNumber() == null
              || in.buildingNumber().isBlank() ? null : in.buildingNumber().trim();

      user.phoneNumber = in.phoneNumber() == null
              || in.phoneNumber().isBlank() ? null : in.phoneNumber().trim();

      UserEntity savedUser = users.save(user);
      return userView(savedUser);
  }
 public UserEntity user(String name){return users.findByUsername(name).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));}

public Map<String, Object> technicianProfile(String actor) {
    UserEntity technician = requireTechnician(actor);
    return technicianProfileView(technician);
}


public Map<String, Object> updateTechnicianProfile(

        String actor,
        TechnicianProfile profile
) {
    if (profile == null) {
        throw bad("Profile information is required");
    }

    // Get the currently authenticated technician
    UserEntity technician = requireTechnician(actor);

    // Validate the full name
    String fullName = profileValue(
            profile.fullName(), 255, "Full name"
    );

    if (fullName == null) {
        throw bad("Full name is required");
    }

    // Update full name
    technician.fullName = fullName;

    // Update other professional profile fields
    technician.phoneNumber = profileValue(
            profile.phoneNumber(), 30, "Phone number"
    );

    technician.specialization = profileValue(
            profile.specialization(), 100, "Specialization"
    );

    technician.skills = profileValue(
            profile.skills(), 2000, "Skills"
    );

    technician.qualifications = profileValue(
            profile.qualifications(), 2000, "Qualifications"
    );

    technician.experience = profileValue(
            profile.experience(), 2000, "Experience"
    );

    // Save all changes to the database
    users.save(technician);

    return technicianProfileView(technician);
}
public Map<String, Object> technicianAvailability(String actor) {
    UserEntity technician = requireTechnician(actor);

    return technicianAvailabilityView(technician);
}
public Map<String, Object> updateTechnicianAvailability(
        String actor,
        TechnicianAvailabilityUpdate update
) {
    if (update == null) {
        throw bad("Availability information is required");
    }

    UserEntity technician = requireTechnician(actor);

    String status = update.availabilityStatus();

    if (status == null) {
        throw bad("Availability status is required");
    }

    status = status.trim().toUpperCase(Locale.ROOT);

    if (!status.equals("AVAILABLE") && !status.equals("UNAVAILABLE")) {
        throw bad("Availability status must be AVAILABLE or UNAVAILABLE");
    }

    String days = profileValue(
            update.workingDays(), 100, "Working days"
    );

    String start = profileValue(
            update.workStartTime(), 5, "Work start time"
    );

    String end = profileValue(
            update.workEndTime(), 5, "Work end time"
    );

    if ((start == null) != (end == null)) {
        throw bad("Both work start time and end time must be provided");
    }

    if (start != null) {
        if (days == null) {
            throw bad("Working days are required when working hours are set");
        }

        try {
            LocalTime startTime = LocalTime.parse(start);
            LocalTime endTime = LocalTime.parse(end);

            if (!startTime.isBefore(endTime)) {
                throw bad("Work start time must be before work end time");
            }

            start = startTime.toString();
            end = endTime.toString();

        } catch (java.time.format.DateTimeParseException ex) {
            throw bad("Working hours must use HH:mm format, for example 08:00");
        }
    }

    if (days != null) {
        Set<String> validDays = Set.of(
                "MONDAY", "TUESDAY", "WEDNESDAY",
                "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"
        );

        Set<String> selectedDays = new LinkedHashSet<>();

        for (String day : days.split(",")) {
            String cleanedDay = day.trim().toUpperCase(Locale.ROOT);

            if (!validDays.contains(cleanedDay)) {
                throw bad("Invalid working day: " + cleanedDay);
            }

            selectedDays.add(cleanedDay);
        }

        if (selectedDays.isEmpty()) {
            throw bad("Select at least one working day");
        }

        days = String.join(", ", selectedDays);
    }

    technician.availabilityStatus = status;
    technician.workingDays = days;
    technician.workStartTime = start;
    technician.workEndTime = end;

    users.save(technician);

    return technicianAvailabilityView(technician);
}

private Map<String, Object> technicianAvailabilityView(
        UserEntity technician
) {
    Map<String, Object> result = new LinkedHashMap<>();

    result.put("id", technician.id);
    result.put("username", technician.username);
    result.put("fullName", technician.fullName);
    result.put("availabilityStatus", technician.availabilityStatus);
    result.put("workingDays", technician.workingDays);
    result.put("workStartTime", technician.workStartTime);
    result.put("workEndTime", technician.workEndTime);

    return result;
}

private String profileValue(
        String value,
        int maxLength,
        String fieldName
) {
    if (value == null || value.isBlank()) {
        return null;
    }

    String cleaned = value.trim();

    if (cleaned.length() > maxLength) {
        throw bad(fieldName + " must not exceed " + maxLength + " characters");
    }

    return cleaned;
}

private Map<String, Object> technicianProfileView(UserEntity technician) {
    Map<String, Object> result = new LinkedHashMap<>();

    result.put("id", technician.id);
    result.put("username", technician.username);
    result.put("fullName", technician.fullName);
    result.put("email", technician.email);
    result.put("role", technician.role);
    result.put("phoneNumber", technician.phoneNumber);
    result.put("specialization", technician.specialization);
    result.put("skills", technician.skills);
    result.put("qualifications", technician.qualifications);
    result.put("experience", technician.experience);

    return result;
}

 public List<Map<String, Object>> list(String actor) {
    UserEntity u = user(actor);

    List<RequestEntity> rows =
            (u.role == UserRole.STUDENT || u.role == UserRole.STAFF)
                    ? requests.findByRequesterUsernameOrderByCreatedAtDesc(actor)
                    : u.role == UserRole.TECHNICIAN
                            ? requests.findByTechnicianUsernameOrderByCreatedAtDesc(actor)
                            : requests.findAllByOrderByCreatedAtDesc();

    // Preserve the existing response for non-technician users.
    if (u.role != UserRole.TECHNICIAN || rows.isEmpty()) {
        return rows.stream()
                .map(this::view)
                .toList();
    }

    // Retrieve assignment history for all technician jobs in one query.
    List<Long> requestIds = rows.stream()
            .map(request -> request.id)
            .toList();

    List<HistoryEntity> assignmentHistory =
            history.findByRequestIdInAndStatusOrderByCreatedAtDesc(
                    requestIds,
                    RequestStatus.ASSIGNED
            );

    // The newest ASSIGNED event is the latest assignment.
    Map<Long, Instant> assignedDates = new HashMap<>();

    for (HistoryEntity event : assignmentHistory) {
        assignedDates.putIfAbsent(
                event.request.id,
                event.createdAt
        );
    }

    // Add the actual assignment timestamp to each technician job.
    return rows.stream()
            .map(request -> {
                Map<String, Object> result =
                        new LinkedHashMap<>(view(request));

                result.put(
                        "assignedAt",
                        assignedDates.get(request.id)
                );

                return result;
            })
            .toList();
}
 public Map<String,Object> create(CreateRequest in,String actor){if(in.title()==null||in.title().isBlank()||in.description()==null||in.description().isBlank()||in.category()==null||in.building()==null)throw bad("Title, description, category and building are required");RequestEntity r=new RequestEntity();r.requester=user(actor);r.title=in.title().trim();r.description=in.description().trim();r.category=in.category();r.building=in.building();r.room=in.room();r.priority=in.priority()==null?PriorityLevel.NORMAL:in.priority();r.requestNumber="REQ-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();requests.save(r);history.save(new HistoryEntity(r,r.requester,r.status,"Request submitted"));return view(r);}
 public Map<String,Object> get(long id,String actor){RequestEntity r=req(id);authorizeRead(r,actor);return view(r);}
 public Map<String,Object> approve(long id,String actor,boolean approve,String reason){RequestEntity r=req(id);require(r.status==RequestStatus.PENDING,"Only pending requests can be reviewed");r.status=approve?RequestStatus.APPROVED:RequestStatus.REJECTED;r.rejectionReason=approve?null:required(reason,"A rejection reason is required");return record(r,actor,approve?"Approved": "Rejected: "+reason);}
 public Map<String,Object> assign(long id,String actor,Assignment in){RequestEntity r=req(id);require(r.status==RequestStatus.APPROVED||r.status==RequestStatus.REOPENED,"Request must be approved or reopened before assignment");UserEntity t=users.findById(in.technicianId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Technician not found"));require(t.role==UserRole.TECHNICIAN&&t.active,"Selected user is not an active technician");r.technician=t;r.instructions=in.instructions();r.status=RequestStatus.ASSIGNED;return record(r,actor,"Assigned to "+t.username);}

public Map<String, Object> progress(
        long id,
        String actor,
        String action,
        String note
) {
    RequestEntity r = req(id);
    UserEntity u = user(actor);

    // Only the assigned technician, supervisor, or admin may update work.
    boolean authorized =
            u.role == UserRole.SUPERVISOR
            || u.role == UserRole.ADMIN
            || Objects.equals(
                    r.technician == null ? null : r.technician.id,
                    u.id
            );

    if (!authorized) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only the assigned technician or supervisor can update work"
        );
    }

    RequestStatus next = switch (action.toUpperCase()) {
        case "ACCEPT" -> RequestStatus.ACCEPTED;
        case "START" -> RequestStatus.IN_PROGRESS;
        case "HOLD" -> RequestStatus.ON_HOLD;
        case "RESUME" -> RequestStatus.IN_PROGRESS;
        case "SUBMIT" -> RequestStatus.PENDING_VERIFICATION;
        case "REOPEN" -> RequestStatus.IN_PROGRESS;
        default -> throw bad(
                "Action must be ACCEPT, START, HOLD, RESUME, SUBMIT or REOPEN"
        );
    };

    boolean validTransition = switch (next) {
        case ACCEPTED -> r.status == RequestStatus.ASSIGNED;
        case IN_PROGRESS ->
                r.status == RequestStatus.ACCEPTED
                || r.status == RequestStatus.ON_HOLD
                || r.status == RequestStatus.REOPENED;
        case ON_HOLD ->
                r.status == RequestStatus.ASSIGNED
                || r.status == RequestStatus.ACCEPTED
                || r.status == RequestStatus.IN_PROGRESS;
        case PENDING_VERIFICATION ->
                r.status == RequestStatus.IN_PROGRESS;
        default -> false;
    };

    require(
            validTransition,
            "Invalid workflow transition from " + r.status + " to " + next
    );

    if (next == RequestStatus.ON_HOLD) {
        required(note, "A reason is required to put work on hold");
    }

    r.status = next;

    return record(
            r,
            actor,
            note == null ? action : note
    );
}

 public Map<String,Object> verify(long id,String actor,Decision d){RequestEntity r=req(id);require(r.status==RequestStatus.PENDING_VERIFICATION,"Work is not waiting for verification");UserEntity verifier=user(actor);require(!Objects.equals(verifier.id,r.technician==null?null:r.technician.id),"Technician cannot verify their own work");require(verifier.role==UserRole.SUPERVISOR||verifier.role==UserRole.ADMIN,"Supervisor role required");if(!d.approve())required(d.reason(),"A reason is required when returning work");r.status=d.approve()?RequestStatus.COMPLETED:RequestStatus.REOPENED;return record(r,actor,d.approve()?"Work verified and completed":"Returned for more work: "+d.reason());}
 public List<Map<String,Object>> technicians(){
    return users.findAll().stream()
            .filter(u -> u.role == UserRole.TECHNICIAN)
            .sorted(Comparator.comparing(u -> u.id))
            .map(this::technicianManagementView)
            .toList();
 }

 public Map<String,Object> technicianDetails(long id){
    UserEntity technician = technicianById(id);
    return technicianManagementView(technician);
 }


public Map<String,Object> updateTechnicianManagement(
        long id, TechnicianManagementUpdate update) {

    if (update == null) {
        throw bad("Technician information is required");
    }

    UserEntity technician = technicianById(id);

    String name = profileValue(update.fullName(), 255, "Full name");
    String email = profileValue(update.email(), 255, "Email");
    String phone = profileValue(update.phoneNumber(), 30, "Phone number");

    String specialization = profileValue(
            update.specialization(), 100, "Specialization"
    );
    String skills = profileValue(
            update.skills(), 2000, "Skills"
    );
    String qualifications = profileValue(
            update.qualifications(), 2000, "Qualifications"
    );
    String experience = profileValue(
            update.experience(), 2000, "Experience"
    );

    if (name == null) {
        throw bad("Full name is required");
    }

    if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
        throw bad("A valid email address is required");
    }

    if (users.existsByEmailAndIdNot(email, technician.id)) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email address is already used"
        );
    }

    technician.fullName = name;
    technician.email = email;
    technician.phoneNumber = phone;

    // Update professional information only when supplied.
    if (update.specialization() != null) {
        technician.specialization = specialization;
    }

    if (update.skills() != null) {
        technician.skills = skills;
    }

    if (update.qualifications() != null) {
        technician.qualifications = qualifications;
    }

    if (update.experience() != null) {
        technician.experience = experience;
    }

    users.save(technician);

    return technicianManagementView(technician);
}


 public Map<String,Object> updateTechnicianStatus(
        long id, TechnicianStatusUpdate update){
    if(update == null) throw bad("Technician status is required");

    UserEntity technician = technicianById(id);

    if(!update.active()){
        List<RequestStatus> activeStatuses = List.of(
                RequestStatus.ASSIGNED,
                RequestStatus.ACCEPTED,
                RequestStatus.IN_PROGRESS,
                RequestStatus.ON_HOLD,
                RequestStatus.PENDING_VERIFICATION,
                RequestStatus.REOPENED
        );

        List<RequestEntity> activeJobs =
                requests.findByTechnician_IdAndStatusIn(
                        technician.id, activeStatuses);

        if(!activeJobs.isEmpty()){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot deactivate this technician: " +
                    activeJobs.size() +
                    " active assigned job(s) must be resolved or reassigned first."
            );
        }
    }

    technician.active = update.active();
    users.save(technician);
    return technicianManagementView(technician);
 }

 private UserEntity technicianById(long id){
    UserEntity technician = users.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Technician not found"));

    if(technician.role != UserRole.TECHNICIAN)
        throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Technician not found");

    return technician;
 }

 private Map<String,Object> technicianManagementView(UserEntity technician){
    Map<String,Object> result = new LinkedHashMap<>();
    List<RequestEntity> assigned =
            requests.findByTechnicianUsernameOrderByCreatedAtDesc(
                    technician.username);

    long activeWorkload = assigned.stream()
            .filter(r -> EnumSet.of(
                    RequestStatus.ASSIGNED,
                    RequestStatus.ACCEPTED,
                    RequestStatus.IN_PROGRESS,
                    RequestStatus.ON_HOLD,
                    RequestStatus.PENDING_VERIFICATION,
                    RequestStatus.REOPENED
            ).contains(r.status))
            .count();

    result.put("id", technician.id);
    result.put("username", technician.username);
    result.put("fullName", technician.fullName);
    result.put("email", technician.email);
    result.put("phoneNumber", technician.phoneNumber);
    result.put("specialization", technician.specialization);
    result.put("skills", technician.skills);
    result.put("qualifications", technician.qualifications);
    result.put("experience", technician.experience);
    result.put("role", technician.role);
    result.put("active", technician.active);
    result.put("availabilityStatus", technician.availabilityStatus);
result.put("workingDays", technician.workingDays);
result.put("workStartTime", technician.workStartTime);
result.put("workEndTime", technician.workEndTime);
    result.put("totalAssigned", assigned.size());
    result.put("activeWorkload", activeWorkload);
    return result;
 }
 public List<Map<String,Object>> history(long id,String actor){RequestEntity r=req(id);authorizeRead(r,actor);return history.findByRequestIdOrderByCreatedAtAsc(id).stream().map(h->Map.<String,Object>of("status",h.status,"actor",h.actor.username,"note",h.note==null?"":h.note,"createdAt",h.createdAt)).toList();}
 public Map<String,Object> report(){List<RequestEntity> all=requests.findAll();Map<String,Long> statuses=new TreeMap<>(),categories=new TreeMap<>();all.forEach(r->{statuses.merge(r.status.name(),1L,Long::sum);categories.merge(r.category,1L,Long::sum);});return Map.of("total",all.size(),"byStatus",statuses,"byCategory",categories);}
 private Map<String,Object> record(RequestEntity r,String actor,String note){r.updatedAt=Instant.now();requests.save(r);history.save(new HistoryEntity(r,user(actor),r.status,note));return view(r);}
 private RequestEntity req(long id){return requests.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Request not found"));}
 private void authorizeRead(RequestEntity r,String actor){UserEntity u=user(actor);if((u.role==UserRole.STUDENT||u.role==UserRole.STAFF)&&!Objects.equals(r.requester.id,u.id))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You can only view your own requests");if(u.role==UserRole.TECHNICIAN&&!Objects.equals(r.technician==null?null:r.technician.id,u.id))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Request is not assigned to you");}
 private Map<String,Object> view(RequestEntity r){return new LinkedHashMap<>(Map.ofEntries(Map.entry("id",r.id),Map.entry("requestNumber",r.requestNumber),Map.entry("title",r.title),Map.entry("description",r.description),Map.entry("category",r.category),Map.entry("building",r.building),Map.entry("room",r.room==null?"":r.room),Map.entry("priority",r.priority),Map.entry("status",r.status),Map.entry("requester",r.requester.username),Map.entry("technician",r.technician==null?"":r.technician.username),Map.entry("instructions",r.instructions==null?"":r.instructions),Map.entry("createdAt",r.createdAt),Map.entry("updatedAt",r.updatedAt)));}
 private Map<String,Object> userView(UserEntity u){return Map.of("id",u.id,"username",u.username,"email",u.email,"fullName",u.fullName,"role",u.role);}
 private String required(String x,String m){if(x==null||x.isBlank())throw bad(m);return x;}
 private void require(boolean ok,String m){if(!ok)throw bad(m);}
 private ResponseStatusException bad(String m) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, m);
}

private UserEntity requireTechnician(String actor) {
    UserEntity technician = user(actor);

    if (technician.role != UserRole.TECHNICIAN) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Technician role required"
        );
    }

    return technician;
}
}
