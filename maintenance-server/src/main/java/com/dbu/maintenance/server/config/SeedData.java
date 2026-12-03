
package com.dbu.maintenance.server.config;

import com.dbu.maintenance.server.persistence.*;
import com.dbu.maintenance.domain.enums.UserRole;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SeedData {

    @Bean
    CommandLineRunner seed(
            UserRepository users,
            SystemSettingRepository settings,
            PasswordEncoder encoder
    ) {
        return args -> {

            // Create default accounts if they do not already exist.
            create(users, encoder, "admin",
                    "admin@dbu.edu.et", "Admin123!",
                    "System Administrator", UserRole.ADMIN);

            create(users, encoder, "supervisor",
                    "supervisor@dbu.edu.et", "Supervisor123!",
                    "Maintenance Supervisor", UserRole.SUPERVISOR);

            create(users, encoder, "technician",
                    "technician@dbu.edu.et", "Technician123!",
                    "Sample Technician", UserRole.TECHNICIAN);

            // Use the administrator as the creator of default settings.
            UserEntity admin = users.findByUsername("admin").orElse(null);

            // Create default settings without overwriting existing values.
            createSetting(settings, "SYSTEM_NAME",
                    "Campus Maintenance Request and Work Order Management System",
                    "Name of the campus maintenance system.", admin);

            createSetting(settings, "SUPPORT_EMAIL",
                    "support@dbu.edu.et",
                    "System support contact email address.", admin);

            createSetting(settings, "DEFAULT_REQUEST_PRIORITY",
                    "NORMAL",
                    "Default priority assigned to new maintenance requests.", admin);

            createSetting(settings, "DEFAULT_WORK_ORDER_DUE_DAYS",
                    "7",
                    "Default number of days allowed to complete a work order.", admin);

            createSetting(settings, "EMAIL_NOTIFICATIONS_ENABLED",
                    "true",
                    "Controls whether email notifications are enabled.", admin);
        };
    }

    private void create(
            UserRepository repository,
            PasswordEncoder encoder,
            String username,
            String email,
            String password,
            String name,
            UserRole role
    ) {
        if (!repository.existsByUsername(username)) {
            repository.save(
                    new UserEntity(
                            username,
                            email,
                            encoder.encode(password),
                            name,
                            role
                    )
            );
        }
    }

    private void createSetting(
            SystemSettingRepository repository,
            String key,
            String value,
            String description,
            UserEntity admin
    ) {
        if (repository.findBySettingKey(key).isEmpty()) {
            repository.save(
                    new SystemSettingEntity(
                            key,
                            value,
                            description,
                            admin
                    )
            );
        }
    }
}
