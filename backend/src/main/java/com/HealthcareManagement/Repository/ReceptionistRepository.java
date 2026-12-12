package com.HealthcareManagement.Repository;

import com.HealthcareManagement.Model.Appointment;
import com.HealthcareManagement.Model.Receptionist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReceptionistRepository extends JpaRepository<Receptionist,Long> {
    @Query("SELECT r FROM Receptionist r JOIN FETCH r.user WHERE r.user.id = :userId")
    Optional<Receptionist> findByUserId(@Param("userId") Long userId);

    @Query("SELECT a FROM Appointment a " +
            "LEFT JOIN FETCH a.patient p LEFT JOIN FETCH p.user LEFT JOIN FETCH p.createdBy LEFT JOIN FETCH p.updatedBy " +
            "LEFT JOIN FETCH a.doctor d LEFT JOIN FETCH d.user " +
            "LEFT JOIN FETCH a.createdBy LEFT JOIN FETCH a.updatedBy " +
            "WHERE a.createdBy.id = :userId ORDER BY a.id DESC")
    List<Appointment> findAllAppointmentsByUserId(@Param("userId") Long userId);
}
