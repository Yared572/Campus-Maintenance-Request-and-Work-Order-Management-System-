package com.dbu.maintenance.server.config;
import com.dbu.maintenance.server.persistence.*;
import com.dbu.maintenance.domain.enums.UserRole;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class SeedData {
 @Bean CommandLineRunner seed(UserRepository users,PasswordEncoder encoder){return args->{create(users,encoder,"admin","admin@dbu.edu.et","Admin123!","System Administrator",UserRole.ADMIN);create(users,encoder,"supervisor","supervisor@dbu.edu.et","Supervisor123!","Maintenance Supervisor",UserRole.SUPERVISOR);create(users,encoder,"technician","technician@dbu.edu.et","Technician123!","Sample Technician",UserRole.TECHNICIAN);};}
 private void create(UserRepository r,PasswordEncoder e,String u,String mail,String pass,String name,UserRole role){if(!r.existsByUsername(u))r.save(new UserEntity(u,mail,e.encode(pass),name,role));}
}
