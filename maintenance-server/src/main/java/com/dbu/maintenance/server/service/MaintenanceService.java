package com.dbu.maintenance.server.service;
import com.dbu.maintenance.server.persistence.*;
import com.dbu.maintenance.application.dto.Requests.*;
import com.dbu.maintenance.domain.enums.*;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.security.SecureRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.*;

@Service @Transactional
public class MaintenanceService {
 private final UserRepository users; private final RequestRepository requests; private final HistoryRepository history; private final RequestPhotoRepository photos; private final PasswordEncoder encoder;
 private final SecureRandom secureRandom=new SecureRandom();
 private final Map<Long,ResetCode> resetCodes=new ConcurrentHashMap<>();
 private record ResetCode(String hash,Instant expiresAt,int attempts) {}
 public MaintenanceService(UserRepository u,RequestRepository r,HistoryRepository h,RequestPhotoRepository p,PasswordEncoder e){users=u;requests=r;history=h;photos=p;encoder=e;}
 public Map<String,Object> register(RegisterUser in){
  String username=in.username()==null?"":in.username().trim();
  String email=in.email()==null?"":in.email().trim();
  String fullName=in.fullName()==null?"":in.fullName().trim();
  if(username.isBlank()||email.isBlank()||in.password()==null||fullName.isBlank())throw bad("Username, email, full name and password are required");
  if(!username.matches("[A-Za-z0-9._-]{3,50}"))throw bad("Username must be 3-50 characters and contain only letters, numbers, dots, underscores or hyphens");
  if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw bad("Enter a valid email address");
  if(in.password().length()<8)throw bad("Password must contain at least 8 characters");
  if(users.existsByUsername(username)||users.existsByEmail(email))throw new ResponseStatusException(HttpStatus.CONFLICT,"Username or email already exists");
  UserRole role;
  try{role=UserRole.valueOf(in.role()==null?"STUDENT":in.role().trim().toUpperCase());}catch(Exception e){throw bad("Choose Student or Staff");}
  if(role!=UserRole.STUDENT&&role!=UserRole.STAFF)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Public registration is limited to student and staff accounts");
  UserEntity u=users.save(new UserEntity(username,email,encoder.encode(in.password()),fullName,role));
  return userView(u);
 }
 public Map<String,Object> login(LoginUser in){
  String login=in.usernameOrEmail()==null?"":in.usernameOrEmail().trim();
  if(login.isBlank()||in.password()==null||in.password().isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid username/email or password");
  UserEntity u=users.findByUsernameOrEmail(login,login).orElse(null);
  if(u==null||!u.active||!encoder.matches(in.password(),u.passwordHash))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid username/email or password");
  return Map.of("username",u.username,"fullName",u.fullName,"role",u.role,"email",u.email);
 }
 public void changePassword(String username,PasswordChange in){
  UserEntity u=users.findByUsername(username).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));
  if(in.currentPassword()==null||!encoder.matches(in.currentPassword(),u.passwordHash))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Current password is incorrect");
  if(in.newPassword()==null||in.newPassword().length()<8)throw bad("New password must contain at least 8 characters");
  if(encoder.matches(in.newPassword(),u.passwordHash))throw bad("Choose a password you have not used before");
  u.passwordHash=encoder.encode(in.newPassword());
  users.save(u);
 }
 public void requestPasswordReset(PasswordResetRequest in){
  if(in==null||in.username()==null||in.username().isBlank())return;
  users.findByUsername(in.username().trim()).filter(u->u.active).ifPresent(u->{
   String code=String.format(Locale.ROOT,"%06d",secureRandom.nextInt(1_000_000));
   resetCodes.put(u.id,new ResetCode(encoder.encode(code),Instant.now().plusSeconds(900),0));
   System.out.println("\n[LOCAL DEVELOPMENT ONLY] Password reset code for "+u.email+": "+code+" (expires in 15 minutes)\n");
  });
 }
 public void confirmPasswordReset(PasswordResetConfirm in){
  if(in==null||in.username()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter your username and reset code");
  UserEntity u=users.findByUsername(in.username().trim()).filter(x->x.active).orElse(null);
  ResetCode reset=u==null?null:resetCodes.get(u.id);
  if(reset==null||Instant.now().isAfter(reset.expiresAt()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Reset code is invalid or expired. Request a new code.");
  if(reset.attempts()>=5){resetCodes.remove(u.id);throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Too many incorrect codes. Request a new reset code.");}
  if(in.code()==null||!encoder.matches(in.code().trim(),reset.hash())){
   resetCodes.put(u.id,new ResetCode(reset.hash(),reset.expiresAt(),reset.attempts()+1));
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Reset code is incorrect. Check the server console and try again.");
  }
  if(in.newPassword()==null||in.newPassword().length()<8)throw bad("New password must contain at least 8 characters");
  if(encoder.matches(in.newPassword(),u.passwordHash))throw bad("Choose a password you have not used before");
  u.passwordHash=encoder.encode(in.newPassword());users.save(u);resetCodes.remove(u.id);
 }
 public UserEntity user(String name){return users.findByUsername(name).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));}
 public List<Map<String,Object>> list(String actor){UserEntity u=user(actor);List<RequestEntity> rows=(u.role==UserRole.STUDENT||u.role==UserRole.STAFF)?requests.findByRequesterUsernameOrderByCreatedAtDesc(actor):u.role==UserRole.TECHNICIAN?requests.findByTechnicianUsernameOrderByCreatedAtDesc(actor):requests.findAllByOrderByCreatedAtDesc();return rows.stream().map(this::view).toList();}
 public Map<String,Object> create(CreateRequest in,String actor){
  UserEntity requester=user(actor);require(requester.role==UserRole.STUDENT||requester.role==UserRole.STAFF,"Only students and staff can submit maintenance requests");
  if(in.title()==null||in.title().isBlank()||in.description()==null||in.description().isBlank()||in.category()==null||in.category().isBlank()||in.building()==null||in.building().isBlank())throw bad("Title, description, category and building are required");
  if(in.title().length()>160||in.description().length()>4000)throw bad("Title is limited to 160 characters and description to 4000 characters");
  RequestEntity r=new RequestEntity();r.requester=requester;r.title=in.title().trim();r.description=in.description().trim();r.category=in.category().trim();r.building=in.building().trim();r.room=in.room()==null?"":in.room().trim();r.priority=in.priority()==null?PriorityLevel.NORMAL:in.priority();r.requestNumber="REQ-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();requests.save(r);history.save(new HistoryEntity(r,r.requester,r.status,"Request submitted"));return view(r);
 }
 public List<Map<String,Object>> duplicates(DuplicateCheck in,String actor){
  UserEntity requester=user(actor);require(requester.role==UserRole.STUDENT||requester.role==UserRole.STAFF,"Duplicate checks are available to student and staff accounts");
  if(in==null||in.title()==null||in.category()==null||in.building()==null)return List.of();
  return requests.findAllByOrderByCreatedAtDesc().stream().filter(r->r.status!=RequestStatus.COMPLETED&&r.status!=RequestStatus.REJECTED)
   .filter(r->r.building.equalsIgnoreCase(in.building().trim())&&r.category.equalsIgnoreCase(in.category().trim()))
   .filter(r->Objects.equals(clean(r.room),clean(in.room())))
   .filter(r->titleSimilarity(r.title,in.title())>=0.5)
   .limit(5).map(r->Map.<String,Object>of("id",r.id,"requestNumber",r.requestNumber,"title",r.title,"building",r.building,"room",r.room==null?"":r.room,"status",r.status.name())).toList();
 }
 public List<Map<String,Object>> uploadPhotos(long id,String actor,List<MultipartFile> files){
  RequestEntity r=req(id);requireRequester(r,actor);if(files==null||files.isEmpty())return List.of();if(files.size()>4)throw bad("You can attach up to 4 photos");
  List<RequestPhotoEntity> saved=new ArrayList<>();
  for(MultipartFile file:files){if(file.isEmpty())continue;if(file.getSize()>5L*1024*1024)throw bad("Each photo must be 5 MB or smaller");String type=file.getContentType()==null?"":file.getContentType().toLowerCase(Locale.ROOT);if(!Set.of("image/jpeg","image/png","image/gif").contains(type))throw bad("Photos must be JPEG, PNG or GIF images");try{String name=file.getOriginalFilename()==null?"photo":file.getOriginalFilename().replace('\\','_').replace('/','_').replace('\r','_').replace('\n','_');saved.add(photos.save(new RequestPhotoEntity(r,name,type,file.getBytes())));}catch(java.io.IOException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Could not read an uploaded photo");}}
  if(!saved.isEmpty())history.save(new HistoryEntity(r,user(actor),r.status,"Uploaded "+saved.size()+" problem photo(s)"));return saved.stream().map(p->Map.<String,Object>of("id",p.id,"fileName",p.fileName,"contentType",p.contentType)).toList();
 }
 public List<Map<String,Object>> photoList(long id,String actor){RequestEntity r=req(id);authorizeRead(r,actor);return photos.findByRequestIdOrderByIdAsc(id).stream().map(p->Map.<String,Object>of("id",p.id,"fileName",p.fileName,"contentType",p.contentType)).toList();}
 public RequestPhotoEntity photo(long id,long photoId,String actor){RequestEntity r=req(id);authorizeRead(r,actor);return photos.findById(photoId).filter(p->p.request.id.equals(id)).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Photo not found"));}
 public Map<String,Object> reviewDecision(long id,String actor,ReviewDecision d){RequestEntity r=req(id);require(r.status==RequestStatus.PENDING,"Only pending requests can be reviewed");String action=d.action()==null?"":d.action().trim().toUpperCase(Locale.ROOT);String reason=d.reason()==null?"":d.reason().trim();switch(action){case "APPROVE"->{r.status=RequestStatus.APPROVED;r.reviewNote="";}case "REJECT"->{r.status=RequestStatus.REJECTED;r.rejectionReason=required(reason,"Enter a reason for rejection");r.reviewNote=reason;}case "REQUEST_INFORMATION"->{r.status=RequestStatus.NEEDS_INFORMATION;r.reviewNote=required(reason,"Tell the requester what information is needed");}default->throw bad("Choose approve, reject or request information");}return record(r,actor,action+(reason.isBlank()?"":" : "+reason));}
 public Map<String,Object> submitInformation(long id,String actor,AdditionalInformation info){RequestEntity r=req(id);requireRequester(r,actor);require(r.status==RequestStatus.NEEDS_INFORMATION,"This request is not waiting for additional information");String text=required(info==null?null:info.text(),"Enter the requested information");r.status=RequestStatus.PENDING;r.reviewNote="";return record(r,actor,"Additional information submitted: "+text);}
 public Map<String,Object> get(long id,String actor){RequestEntity r=req(id);authorizeRead(r,actor);return view(r);}
 public Map<String,Object> approve(long id,String actor,boolean approve,String reason){RequestEntity r=req(id);require(r.status==RequestStatus.PENDING,"Only pending requests can be reviewed");r.status=approve?RequestStatus.APPROVED:RequestStatus.REJECTED;r.rejectionReason=approve?null:required(reason,"A rejection reason is required");return record(r,actor,approve?"Approved": "Rejected: "+reason);}
 public Map<String,Object> assign(long id,String actor,Assignment in){RequestEntity r=req(id);require(r.status==RequestStatus.APPROVED||r.status==RequestStatus.REOPENED,"Request must be approved or reopened before assignment");UserEntity t=users.findById(in.technicianId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Technician not found"));require(t.role==UserRole.TECHNICIAN&&t.active,"Selected user is not an active technician");r.technician=t;r.instructions=in.instructions();r.status=RequestStatus.ASSIGNED;return record(r,actor,"Assigned to "+t.username);}
 public Map<String,Object> progress(long id,String actor,String action,String note){RequestEntity r=req(id);UserEntity u=user(actor);require(u.role==UserRole.SUPERVISOR||u.role==UserRole.ADMIN||Objects.equals(r.technician==null?null:r.technician.id,u.id),"Only assigned technician or supervisor can update work");RequestStatus next=switch(action.toUpperCase()){case "ACCEPT"->RequestStatus.ACCEPTED;case "START"->RequestStatus.IN_PROGRESS;case "HOLD"->RequestStatus.ON_HOLD;case "RESUME"->RequestStatus.IN_PROGRESS;case "SUBMIT"->RequestStatus.PENDING_VERIFICATION;case "REOPEN"->RequestStatus.IN_PROGRESS;default->throw bad("Action must be ACCEPT, START, HOLD, RESUME, SUBMIT or REOPEN");}; boolean ok=switch(next){case ACCEPTED->r.status==RequestStatus.ASSIGNED;case IN_PROGRESS->r.status==RequestStatus.ACCEPTED||r.status==RequestStatus.ON_HOLD||r.status==RequestStatus.REOPENED;case ON_HOLD->r.status==RequestStatus.ASSIGNED||r.status==RequestStatus.ACCEPTED||r.status==RequestStatus.IN_PROGRESS;case PENDING_VERIFICATION->r.status==RequestStatus.IN_PROGRESS;default->false;};require(ok,"Invalid workflow transition from "+r.status+" to "+next);if(next==RequestStatus.ON_HOLD)required(note,"A reason is required to put work on hold");r.status=next;return record(r,actor,note==null?action:note);}
 public Map<String,Object> verify(long id,String actor,Decision d){RequestEntity r=req(id);require(r.status==RequestStatus.PENDING_VERIFICATION,"Work is not waiting for verification");UserEntity verifier=user(actor);require(!Objects.equals(verifier.id,r.technician==null?null:r.technician.id),"Technician cannot verify their own work");require(verifier.role==UserRole.SUPERVISOR||verifier.role==UserRole.ADMIN,"Supervisor role required");if(!d.approve())required(d.reason(),"A reason is required when returning work");r.status=d.approve()?RequestStatus.COMPLETED:RequestStatus.REOPENED;return record(r,actor,d.approve()?"Work verified and completed":"Returned for more work: "+d.reason());}
 public List<Map<String,Object>> technicians(){return users.findByRoleAndActiveTrue(UserRole.TECHNICIAN).stream().map(this::userView).toList();}
 public List<Map<String,Object>> history(long id,String actor){RequestEntity r=req(id);authorizeRead(r,actor);return history.findByRequestIdOrderByCreatedAtAsc(id).stream().map(h->Map.<String,Object>of("status",h.status,"actor",h.actor.username,"note",h.note==null?"":h.note,"createdAt",h.createdAt)).toList();}
 public Map<String,Object> report(){List<RequestEntity> all=requests.findAll();Map<String,Long> statuses=new TreeMap<>(),categories=new TreeMap<>();all.forEach(r->{statuses.merge(r.status.name(),1L,Long::sum);categories.merge(r.category,1L,Long::sum);});return Map.of("total",all.size(),"byStatus",statuses,"byCategory",categories);}
 private Map<String,Object> record(RequestEntity r,String actor,String note){r.updatedAt=Instant.now();requests.save(r);history.save(new HistoryEntity(r,user(actor),r.status,note));return view(r);}
 private RequestEntity req(long id){return requests.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Request not found"));}
 private void authorizeRead(RequestEntity r,String actor){UserEntity u=user(actor);if((u.role==UserRole.STUDENT||u.role==UserRole.STAFF)&&!Objects.equals(r.requester.id,u.id))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You can only view your own requests");if(u.role==UserRole.TECHNICIAN&&!Objects.equals(r.technician==null?null:r.technician.id,u.id))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Request is not assigned to you");}
 private Map<String,Object> view(RequestEntity r){return new LinkedHashMap<>(Map.ofEntries(Map.entry("id",r.id),Map.entry("requestNumber",r.requestNumber),Map.entry("title",r.title),Map.entry("description",r.description),Map.entry("category",r.category),Map.entry("building",r.building),Map.entry("room",r.room==null?"":r.room),Map.entry("priority",r.priority),Map.entry("status",r.status),Map.entry("requester",r.requester.username),Map.entry("technician",r.technician==null?"":r.technician.username),Map.entry("instructions",r.instructions==null?"":r.instructions),Map.entry("reviewNote",r.reviewNote==null?"":r.reviewNote),Map.entry("rejectionReason",r.rejectionReason==null?"":r.rejectionReason),Map.entry("createdAt",r.createdAt),Map.entry("updatedAt",r.updatedAt)));}
 private Map<String,Object> userView(UserEntity u){return Map.of("id",u.id,"username",u.username,"email",u.email,"fullName",u.fullName,"role",u.role);}
 private String required(String x,String m){if(x==null||x.isBlank())throw bad(m);return x;}
 private String clean(String s){return s==null?"":s.trim().toLowerCase(Locale.ROOT);}
 private double titleSimilarity(String first,String second){Set<String>a=new HashSet<>(Arrays.asList(clean(first).replaceAll("[^a-z0-9 ]"," ").split("\\s+")));Set<String>b=new HashSet<>(Arrays.asList(clean(second).replaceAll("[^a-z0-9 ]"," ").split("\\s+")));a.removeIf(String::isBlank);b.removeIf(String::isBlank);if(a.isEmpty()||b.isEmpty())return 0;Set<String>both=new HashSet<>(a);both.retainAll(b);Set<String>either=new HashSet<>(a);either.addAll(b);return (double)both.size()/either.size();}
 private void requireRequester(RequestEntity r,String actor){UserEntity u=user(actor);require((u.role==UserRole.STUDENT||u.role==UserRole.STAFF)&&Objects.equals(r.requester.id,u.id),"You can only update your own maintenance requests");}
 private void require(boolean ok,String m){if(!ok)throw bad(m);}
 private ResponseStatusException bad(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
}
