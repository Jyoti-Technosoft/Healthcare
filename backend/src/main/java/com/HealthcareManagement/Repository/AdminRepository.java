package com.HealthcareManagement.Repository;

import com.HealthcareManagement.Model.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin,Long> {
    @Query("SELECT a FROM Admin a LEFT JOIN FETCH a.user WHERE a.user.id = :userId")
    Optional<Admin> findByUserId(@Param("userId") Long userId);
}
