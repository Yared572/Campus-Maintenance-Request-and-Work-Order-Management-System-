package com.dbu.maintenance.server.persistence;
import com.dbu.maintenance.domain.enums.UserRole;
import com.dbu.maintenance.domain.enums.TechnicianAvailability;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;
@Entity @Table(name="users")
public class UserEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true) public String username;
 @Column(nullable=false,unique=true) public String email;
 @Column(nullable=false) public String passwordHash;
 @Column(nullable=false) public String fullName;
 @Enumerated(EnumType.STRING) @Column(nullable=false) public UserRole role;
 @ElementCollection(fetch=FetchType.EAGER)
 @CollectionTable(name="technician_skills",joinColumns=@JoinColumn(name="user_id"))
 @Column(name="skill",nullable=false)
 public Set<String> technicianSkills=new HashSet<>();
 @Enumerated(EnumType.STRING)
 public TechnicianAvailability availability=TechnicianAvailability.AVAILABLE;
 public boolean active=true;
 protected UserEntity(){}
 public UserEntity(String u,String e,String p,String n,UserRole r){username=u;email=e;passwordHash=p;fullName=n;role=r;}
}
