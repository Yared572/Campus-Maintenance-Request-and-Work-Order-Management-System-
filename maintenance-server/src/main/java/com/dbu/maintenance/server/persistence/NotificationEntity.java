
package com.dbu.maintenance.server.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class NotificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    public UserEntity recipient;

    @ManyToOne(optional = false)
    public UserEntity sender;

    @Column(nullable = false, length = 200)
    public String title;

    @Column(nullable = false, length = 4000)
    public String message;

    @Column(nullable = false, length = 50)
    public String type = "GENERAL";

    @Column(nullable = false)
    public boolean read = false;

    public Instant createdAt = Instant.now();

    protected NotificationEntity() {}

    public NotificationEntity(
            UserEntity recipient,
            UserEntity sender,
            String title,
            String message,
            String type
    ) {
        this.recipient = recipient;
        this.sender = sender;
        this.title = title;
        this.message = message;
        this.type = type == null || type.isBlank()
                ? "GENERAL"
                : type.trim().toUpperCase();
    }
}
