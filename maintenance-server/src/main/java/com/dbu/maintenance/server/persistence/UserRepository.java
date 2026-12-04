
package com.dbu.maintenance.server.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import com.dbu.maintenance.domain.enums.UserRole;
import java.util.*;

public interface UserRepository
        extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<UserEntity> findByRoleAndActiveTrue(UserRole role);

    List<UserEntity> findAllByOrderByIdAsc();

    List<UserEntity> findByRoleInOrderByIdAsc(
            Collection<UserRole> roles
    );
}
