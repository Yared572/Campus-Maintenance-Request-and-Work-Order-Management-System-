package com.dbu.maintenance.server.persistence;
import com.dbu.maintenance.domain.enums.UserRole;
import jakarta.persistence.*;
@Entity @Table(name="users")
public class UserEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true) public String username;
 @Column(nullable=false,unique=true) public String email;
 @Column(nullable=false) public String passwordHash;
 @Column(nullable=false) public String fullName;
 @Enumerated(EnumType.STRING) @Column(nullable=false) public UserRole role;
 public boolean active=true;
 protected UserEntity(){}
 public UserEntity(String u,String e,String p,String n,UserRole r){username=u;email=e;passwordHash=p;fullName=n;role=r;}
}
