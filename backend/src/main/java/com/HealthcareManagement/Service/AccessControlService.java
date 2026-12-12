package com.HealthcareManagement.Service;

import com.HealthcareManagement.Model.Appointment;
import com.HealthcareManagement.Model.Patient;
import com.HealthcareManagement.Repository.PatientRepository;
import com.HealthcareManagement.Service.impl.UserInfoDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AccessControlService {

    @Autowired
    private PatientRepository patientRepository;

    public UserInfoDetails getCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserInfoDetails)) {
            throw new AccessDeniedException("Authentication required");
        }
        return (UserInfoDetails) authentication.getPrincipal();
    }

    public Long getCurrentUserId() {
        return getCurrentPrincipal().getId();
    }

    public Set<String> getCurrentAuthorities() {
        return getCurrentPrincipal().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    public boolean hasAnyRole(String... roles) {
        Set<String> authorities = getCurrentAuthorities();
        return Arrays.stream(roles).anyMatch(authorities::contains);
    }

    public boolean isAdminOrSuperAdmin() {
        return hasAnyRole("SuperAdmin", "Admin");
    }

    public void assertSelfOrAdmin(Long targetUserId) {
        if (isAdminOrSuperAdmin()) {
            return;
        }
        if (!getCurrentUserId().equals(targetUserId)) {
            throw new AccessDeniedException("You are not authorized to access another user's profile");
        }
    }

    public Patient resolveCurrentPatient() {
        Long currentUserId = getCurrentUserId();
        return patientRepository.findByUserId(currentUserId)
                .orElseThrow(() -> new AccessDeniedException("Patient profile not found for current user"));
    }

    public void assertPatientRecordAccess(Patient patient) {
        if (hasAnyRole("SuperAdmin", "Admin", "Receptionist", "Doctor")) {
            return;
        }
        if (patient == null || patient.getUser() == null || !getCurrentUserId().equals(patient.getUser().getId())) {
            throw new AccessDeniedException("You are not authorized to access another patient's records");
        }
    }

    public void assertAppointmentAccess(Appointment appointment) {
        if (hasAnyRole("SuperAdmin", "Admin", "Receptionist", "Doctor")) {
            return;
        }
        if (appointment == null || appointment.getPatient() == null || appointment.getPatient().getUser() == null
                || !getCurrentUserId().equals(appointment.getPatient().getUser().getId())) {
            throw new AccessDeniedException("You are not authorized to access this appointment");
        }
    }
}
