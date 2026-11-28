package com.dbu.maintenance.server.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RequestRepository extends JpaRepository<RequestEntity,Long>{List<RequestEntity> findByRequesterUsernameOrderByCreatedAtDesc(String username); List<RequestEntity> findByTechnicianUsernameOrderByCreatedAtDesc(String username); List<RequestEntity> findAllByOrderByCreatedAtDesc();}
