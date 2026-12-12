package com.HealthcareManagement.Controller;

import com.HealthcareManagement.Model.Patient;
import com.HealthcareManagement.Model.User;
import com.HealthcareManagement.Model.UserDTO;
import com.HealthcareManagement.Repository.PatientRepository;
import com.HealthcareManagement.Repository.UserRepository;
import com.HealthcareManagement.Service.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$"
    );

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuditLogService auditLogService;

    @PostMapping("/registerPatient")
    @Transactional
    public ResponseEntity<?> registerPublicPatient(@RequestBody UserDTO userDTO) {
        if (userDTO.getEmail() == null || !EMAIL_PATTERN.matcher(userDTO.getEmail().trim()).matches()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please enter a valid email address"));
        }
        if (userDTO.getPassword() == null || userDTO.getPassword().length() < 6) {
            return ResponseEntity.badRequest().body(Map.of("message", "Password must be at least 6 characters"));
        }
        if (userDTO.getName() == null || userDTO.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Full name is required"));
        }
        if (userDTO.getContact() == null || userDTO.getContact().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Contact number is required"));
        }

        String normalizedEmail = userDTO.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "An account with this email already exists"));
        }

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        // Public self-registration always forces Patient role regardless of request payload
        user.setRole("Patient");
        user.setEnabled(true);
        user.setCreatedTime(now);
        user.setUpdatedTime(now);
        User savedUser = userRepository.save(user);

        Patient patient = new Patient();
        patient.setName(userDTO.getName().trim());
        patient.setContact(userDTO.getContact().trim());
        patient.setGender(userDTO.getGender());
        patient.setDateOfBirth(userDTO.getDateOfBirth());
        patient.setAge(userDTO.getAge());
        patient.setWeight(userDTO.getWeight());
        patient.setHeight(userDTO.getHeight());
        patient.setAddress(userDTO.getAddress());
        patient.setBloodGroup(userDTO.getBloodGroup());
        patient.setCreatedBy(savedUser);
        patient.setUpdatedBy(savedUser);
        patient.setCreatedTime(now);
        patient.setUpdatedTime(now);
        patient.setUser(savedUser);
        patientRepository.save(patient);

        auditLogService.logAs(normalizedEmail, "Patient", "PATIENT_SELF_REGISTERED",
                "User", String.valueOf(savedUser.getId()), "Patient account registered via public portal");

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Patient account registered successfully"));
    }
}
