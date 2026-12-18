package com.HealthcareManagement.Controller;

import com.HealthcareManagement.Model.Appointment;
import com.HealthcareManagement.Model.DoctorLeave;
import com.HealthcareManagement.Model.Patient;
import com.HealthcareManagement.Model.UserDTO;
import com.HealthcareManagement.Repository.AppointmentRepository;
import com.HealthcareManagement.Repository.DoctorLeaveRepository;
import com.HealthcareManagement.Repository.HealthReportRepository;
import com.HealthcareManagement.Repository.PatientRepository;
import com.HealthcareManagement.Service.AccessControlService;
import com.HealthcareManagement.Service.AuditLogService;
import com.HealthcareManagement.Service.PdfExportService;
import com.HealthcareManagement.Service.impl.PatientServiceImpl;
import io.swagger.annotations.Api;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/patient")
@Api(value = "Patient Controller", tags = "Patient Controller", description = "APIs for patient-related operations")

public class PatientController {

    @Autowired
    AppointmentRepository appointmentRepository;

    @Autowired
    PatientServiceImpl patientService;

    @Autowired
    PatientRepository patientRepository;

    @Autowired
    HealthReportRepository healthReportRepository;

    @Autowired
    DoctorLeaveRepository doctorLeaveRepository;

    @Autowired
    AccessControlService accessControlService;

    @Autowired
    PdfExportService pdfExportService;

    @Autowired
    AuditLogService auditLogService;

    @GetMapping("/auth/new/allAppointments/{patientId}")
    @PreAuthorize("hasAnyAuthority('Patient','Doctor','Receptionist','Admin','SuperAdmin')")
    public ResponseEntity<List> getAllAppointments(@PathVariable Long patientId) {
        Optional<Patient> patient = patientRepository.findById(patientId);

        if (patient.isEmpty()) {
            String errorMessage = "Patient with ID " + patientId + " not found.";
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonList(new Object[]{errorMessage}));
        }

        accessControlService.assertPatientRecordAccess(patient.get());

        List appointments = appointmentRepository.findByPatientId(patientId);

        if (appointments.isEmpty()) {
            String errorMessage = "No appointments found for the patient with ID " + patientId + ".";
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body(Collections.singletonList(new Object[]{errorMessage}));
        }
        return new ResponseEntity<>(appointments, HttpStatus.OK);
    }

    @PutMapping("/auth/updatePatientProfile/{userId}")
    @PreAuthorize("hasAnyAuthority('Patient','Admin','SuperAdmin')")
    public ResponseEntity<String> UpdateProfile(@PathVariable Long userId, @RequestBody UserDTO userDTO, @RequestHeader("Authorization") String authHeader){
        return patientService.updateprofile(userId,userDTO);
    }

    @PutMapping("/auth/cancelAppointment/{appointmentId}")
    @PreAuthorize("hasAnyAuthority('Patient','Receptionist','Admin','SuperAdmin')")
    public ResponseEntity<?> cancelAppointment(@PathVariable Long appointmentId) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Appointment not found"));
        }
        Appointment appointment = optionalAppointment.get();
        accessControlService.assertAppointmentAccess(appointment);

        if (healthReportRepository.existsByAppointmentId(appointmentId)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Completed appointments with health reports cannot be cancelled"));
        }
        if ("-1".equals(appointment.getArrive())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Appointment is already cancelled"));
        }

        appointment.setArrive("-1");
        appointment.setUpdatedTime(LocalDateTime.now());
        appointmentRepository.save(appointment);
        auditLogService.log("APPOINTMENT_CANCELLED", "Appointment", String.valueOf(appointmentId), "Appointment marked cancelled");
        return ResponseEntity.ok(Map.of("message", "Appointment cancelled successfully"));
    }

    @PutMapping("/auth/rescheduleAppointment/{appointmentId}")
    @PreAuthorize("hasAnyAuthority('Patient','Receptionist','Admin','SuperAdmin')")
    public ResponseEntity<?> rescheduleAppointment(@PathVariable Long appointmentId, @RequestBody UserDTO userDTO) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Appointment not found"));
        }
        Appointment appointment = optionalAppointment.get();
        accessControlService.assertAppointmentAccess(appointment);

        if (healthReportRepository.existsByAppointmentId(appointmentId)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Completed appointments cannot be rescheduled"));
        }
        String newDate = userDTO.getAppointmentDate();
        String newTime = userDTO.getAppointmentTime();
        if (newDate == null || newTime == null || !newTime.contains(" to ")) {
            return ResponseEntity.badRequest().body(Map.of("message", "Valid new appointmentDate and appointmentTime are required"));
        }
        if (LocalDate.parse(newDate).isBefore(LocalDate.now())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Cannot reschedule to a past date"));
        }
        String[] parts = newTime.split(" to ");
        Long doctorId = appointment.getDoctor().getId();
        int booked = appointmentRepository.countAppointmentsByDoctorIdAndDateTimeRange(doctorId, newDate, parts[0], parts[1]);
        if (booked >= 20) {
            return ResponseEntity.badRequest().body(Map.of("message", "Selected slot is full"));
        }
        List<DoctorLeave> leaves = doctorLeaveRepository.findByDoctorId(doctorId);
        for (DoctorLeave leave : leaves) {
            if (newDate.compareTo(leave.getFromDate()) >= 0 && newDate.compareTo(leave.getToDate()) <= 0) {
                if (leave.getFromTime() == null || leave.getToTime() == null
                        || leave.getFromTime().trim().isEmpty() || leave.getFromTime().equals(leave.getToTime())
                        || (parts[0].compareTo(leave.getFromTime()) >= 0 && parts[0].compareTo(leave.getToTime()) < 0)) {
                    return ResponseEntity.badRequest().body(Map.of("message", "Doctor is on leave during the selected date/time"));
                }
            }
        }

        appointment.setAppointmentDate(newDate);
        appointment.setAppointmentTime(newTime);
        appointment.setArrive("0");
        appointment.setUpdatedTime(LocalDateTime.now());
        appointmentRepository.save(appointment);
        auditLogService.log("APPOINTMENT_RESCHEDULED", "Appointment", String.valueOf(appointmentId),
                "Rescheduled to " + newDate + " (" + newTime + ")");
        return ResponseEntity.ok(Map.of("message", "Appointment rescheduled successfully"));
    }

    @GetMapping("/auth/appointment/{appointmentId}/receipt")
    @PreAuthorize("hasAnyAuthority('Patient','Receptionist','Admin','SuperAdmin')")
    public ResponseEntity<byte[]> downloadReceiptPdf(@PathVariable Long appointmentId) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Appointment appointment = optionalAppointment.get();
        accessControlService.assertAppointmentAccess(appointment);

        byte[] pdfBytes = pdfExportService.generateAppointmentReceiptPdf(appointment);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("AegisHealth-Receipt-APT-" + appointmentId + ".pdf")
                .build());
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
