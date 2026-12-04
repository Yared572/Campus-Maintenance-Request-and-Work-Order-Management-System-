
package com.dbu.maintenance.server.persistence;

import com.dbu.maintenance.domain.enums.UserRole;
import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true)
    public String username;

    @Column(nullable = false, unique = true)
    public String email;

    @Column(nullable = false)
    public String passwordHash;

    @Column(nullable = false)
    public String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public UserRole role;

    public boolean active = true;

    // Technician professional profile fields
    @Column(length = 30)
    public String phoneNumber;

    // Optional registration and institutional profile fields
    @Column(length = 50)
    public String institutionalId;

    @Column(length = 100)
    public String department;

    @Column(name = "academic_year", length = 30)
    public String year;

    @Column(length = 50)
    public String buildingNumber;

    @Column(length = 100)
    public String specialization;

    @Column(length = 2000)
    public String skills;

    @Column(length = 2000)
    public String qualifications;

    @Column(length = 2000)
    public String experience;
    // Technician availability information
@Column(length = 20)
public String availabilityStatus = "AVAILABLE";

@Column(length = 100)
public String workingDays;

@Column(length = 5)
public String workStartTime;

@Column(length = 5)
public String workEndTime;

    protected UserEntity() {}

    public UserEntity(
            String u,
            String e,
            String p,
            String n,
            UserRole r
    ) {
        username = u;
        email = e;
        passwordHash = p;
        fullName = n;
        role = r;
    }
}
