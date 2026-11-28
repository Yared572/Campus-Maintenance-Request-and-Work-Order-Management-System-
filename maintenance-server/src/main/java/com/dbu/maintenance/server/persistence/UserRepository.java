package com.dbu.maintenance.server.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import com.dbu.maintenance.domain.enums.UserRole;
import java.util.*;
public interface UserRepository extends JpaRepository<UserEntity,Long>{
 Optional<UserEntity> findByUsername(String username);
 Optional<UserEntity> findByUsernameOrEmail(String username,String email);
 boolean existsByUsername(String username);
 boolean existsByEmail(String email);
 List<UserEntity> findByRoleAndActiveTrue(UserRole role);
}
