package com.HealthcareManagement.Repository;

import com.HealthcareManagement.Model.HealthReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HealthReportRepository extends JpaRepository<HealthReport,Long> {

    @Query("SELECT DISTINCT hr FROM HealthReport hr " +
            "LEFT JOIN FETCH hr.prescriptions " +
            "LEFT JOIN FETCH hr.appointment a " +
            "LEFT JOIN FETCH a.patient p LEFT JOIN FETCH p.user LEFT JOIN FETCH p.createdBy LEFT JOIN FETCH p.updatedBy " +
            "LEFT JOIN FETCH a.doctor d LEFT JOIN FETCH d.user " +
            "LEFT JOIN FETCH a.createdBy LEFT JOIN FETCH a.updatedBy " +
            "LEFT JOIN FETCH hr.createdBy LEFT JOIN FETCH hr.updatedBy " +
            "ORDER BY hr.id DESC")
    List<HealthReport> findAllWithDetails();

    @Query("SELECT DISTINCT hr FROM HealthReport hr " +
            "LEFT JOIN FETCH hr.prescriptions " +
            "LEFT JOIN FETCH hr.appointment a " +
            "LEFT JOIN FETCH a.patient p LEFT JOIN FETCH p.user LEFT JOIN FETCH p.createdBy LEFT JOIN FETCH p.updatedBy " +
            "LEFT JOIN FETCH a.doctor d LEFT JOIN FETCH d.user " +
            "LEFT JOIN FETCH a.createdBy LEFT JOIN FETCH a.updatedBy " +
            "LEFT JOIN FETCH hr.createdBy LEFT JOIN FETCH hr.updatedBy " +
            "WHERE hr.appointment.id = :appointmentId")
    List<HealthReport> findByAppointmentId(@Param("appointmentId") Long appointmentId);

    @Query("SELECT DISTINCT hr FROM HealthReport hr " +
            "LEFT JOIN FETCH hr.prescriptions " +
            "LEFT JOIN FETCH hr.appointment a " +
            "LEFT JOIN FETCH a.patient p LEFT JOIN FETCH p.user LEFT JOIN FETCH p.createdBy LEFT JOIN FETCH p.updatedBy " +
            "LEFT JOIN FETCH a.doctor d LEFT JOIN FETCH d.user " +
            "LEFT JOIN FETCH a.createdBy LEFT JOIN FETCH a.updatedBy " +
            "LEFT JOIN FETCH hr.createdBy LEFT JOIN FETCH hr.updatedBy " +
            "WHERE p.user.id = :userId ORDER BY hr.id DESC")
    List<HealthReport> findByPatientUserId(@Param("userId") Long userId);

    @Query("SELECT hr.appointment.id FROM HealthReport hr WHERE hr.appointment.id IN :appointmentIds")
    List<Long> findReportedAppointmentIds(@Param("appointmentIds") List<Long> appointmentIds);

    boolean existsByAppointmentId(Long appointmentId);
}
