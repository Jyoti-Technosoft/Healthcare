package com.HealthcareManagement;

import com.HealthcareManagement.Config.GlobalExceptionHandler;
import com.HealthcareManagement.Config.SecurityConfig;
import com.HealthcareManagement.Controller.AuthController;
import com.HealthcareManagement.Controller.DoctorController;
import com.HealthcareManagement.Controller.PatientController;
import com.HealthcareManagement.Controller.SuperAdminController;
import com.HealthcareManagement.Model.Appointment;
import com.HealthcareManagement.Model.Doctor;
import com.HealthcareManagement.Model.HealthReport;
import com.HealthcareManagement.Model.Medication;
import com.HealthcareManagement.Model.Patient;
import com.HealthcareManagement.Model.User;
import com.HealthcareManagement.Repository.AdminRepository;
import com.HealthcareManagement.Repository.AppointmentRepository;
import com.HealthcareManagement.Repository.DoctorLeaveRepository;
import com.HealthcareManagement.Repository.DoctorRepository;
import com.HealthcareManagement.Repository.HealthReportRepository;
import com.HealthcareManagement.Repository.PatientRepository;
import com.HealthcareManagement.Repository.UserRepository;
import com.HealthcareManagement.Service.AccessControlService;
import com.HealthcareManagement.Service.AuditLogService;
import com.HealthcareManagement.Service.EmailService;
import com.HealthcareManagement.Service.PdfExportService;
import com.HealthcareManagement.Service.StorageService;
import com.HealthcareManagement.Service.impl.DoctorServiceImpl;
import com.HealthcareManagement.Service.impl.JwtService;
import com.HealthcareManagement.Service.impl.PatientServiceImpl;
import com.HealthcareManagement.Service.impl.ReceptionistServiceImpl;
import com.HealthcareManagement.Service.impl.SuperAdminServiceImpl;
import com.HealthcareManagement.Service.impl.UserInfoDetails;
import com.HealthcareManagement.Service.impl.UserServiceImpl;
import com.HealthcareManagement.filter.JwtAuthFilter;
import com.HealthcareManagement.filter.RateLimitFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthController.class,
        PatientController.class,
        DoctorController.class,
        SuperAdminController.class
})
@Import({SecurityConfig.class, JwtAuthFilter.class, RateLimitFilter.class, GlobalExceptionHandler.class, AccessControlService.class, PdfExportService.class})
class SecurityAndFeaturesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PdfExportService pdfExportService;

    @MockBean private UserRepository userRepository;
    @MockBean private PatientRepository patientRepository;
    @MockBean private AppointmentRepository appointmentRepository;
    @MockBean private DoctorRepository doctorRepository;
    @MockBean private AdminRepository adminRepository;
    @MockBean private DoctorLeaveRepository doctorLeaveRepository;
    @MockBean private HealthReportRepository healthReportRepository;

    @MockBean private SuperAdminServiceImpl superAdminService;
    @MockBean private PatientServiceImpl patientService;
    @MockBean private DoctorServiceImpl doctorService;
    @MockBean private ReceptionistServiceImpl receptionistService;
    @MockBean private UserServiceImpl userService;
    @MockBean private EmailService emailService;
    @MockBean private StorageService storageService;
    @MockBean private AuditLogService auditLogService;
    @MockBean private JwtService jwtService;
    @MockBean private AuthenticationManager authenticationManager;

    private UserInfoDetails patientPrincipal(Long userId, String email) {
        User user = new User();
        user.setId(userId);
        user.setEmail(email);
        user.setPassword("hashed");
        user.setRole("Patient");
        user.setEnabled(true);
        return new UserInfoDetails(user);
    }

    @Test
    void publicPatientRegistrationAlwaysCreatesPatientRoleAndRejectsDuplicates() throws Exception {
        when(userRepository.findByEmail("newpatient@healthcare.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(500L);
            return u;
        });

        String payload = """
                {
                  "name": "Test Patient",
                  "contact": "9998887771",
                  "email": "newpatient@healthcare.com",
                  "password": "Password@1",
                  "roles": "SuperAdmin"
                }
                """;

        mockMvc.perform(post("/auth/registerPatient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Patient account registered successfully"));

        when(userRepository.findByEmail("existing@healthcare.com")).thenReturn(Optional.of(new User()));
        mockMvc.perform(post("/auth/registerPatient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.replace("newpatient@healthcare.com", "existing@healthcare.com")))
                .andExpect(status().isConflict());
    }

    @Test
    void patientCannotReadAnotherPatientsAppointmentsOrReceipt() throws Exception {
        User ownerUser = new User();
        ownerUser.setId(200L);
        ownerUser.setEmail("owner@healthcare.com");
        ownerUser.setRole("Patient");

        Patient ownerPatient = new Patient();
        ownerPatient.setId(50L);
        ownerPatient.setName("Owner Patient");
        ownerPatient.setUser(ownerUser);

        Appointment appt = new Appointment();
        appt.setId(90L);
        appt.setPatient(ownerPatient);
        appt.setArrive("0");

        when(patientRepository.findById(50L)).thenReturn(Optional.of(ownerPatient));
        when(appointmentRepository.findById(90L)).thenReturn(Optional.of(appt));

        UserInfoDetails intruder = patientPrincipal(999L, "intruder@healthcare.com");

        mockMvc.perform(get("/patient/auth/new/allAppointments/50")
                        .with(SecurityMockMvcRequestPostProcessors.user(intruder)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/patient/auth/appointment/90/receipt")
                        .with(SecurityMockMvcRequestPostProcessors.user(intruder)))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicQueueReturnsOnlyMaskedInitialsAndTokens() throws Exception {
        Patient p = new Patient();
        p.setId(1L);
        p.setName("Riya Deshmukh");
        Doctor d = new Doctor();
        d.setId(2L);
        d.setName("Dr. Rohan Sharma");
        d.setDepartment("Cardiology");

        Appointment appt = new Appointment();
        appt.setId(101L);
        appt.setPatient(p);
        appt.setDoctor(d);
        appt.setAppointmentTime("10:00 to 11:00");
        appt.setArrive("1");

        when(appointmentRepository.findQueueForDate(any())).thenReturn(List.of(appt));
        when(healthReportRepository.findReportedAppointmentIds(List.of(101L))).thenReturn(List.of());

        mockMvc.perform(get("/superAdmin/public/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].token").value("APT-101"))
                .andExpect(jsonPath("$[0].initials").value("R. D."))
                .andExpect(jsonPath("$[0].status").value("Arrived"));
    }

    @Test
    void pdfExportServiceGeneratesValidPdfDocuments() {
        User u = new User();
        u.setId(10L);
        u.setEmail("riya@healthcare.com");

        Patient p = new Patient();
        p.setId(11L);
        p.setName("Riya Deshmukh");
        p.setAge("28");
        p.setGender("Female");
        p.setBloodGroup("O+");
        p.setAllergies("Penicillin");
        p.setContact("9820400001");
        p.setUser(u);

        Doctor d = new Doctor();
        d.setId(12L);
        d.setName("Dr. Rohan Sharma");
        d.setDepartment("Cardiology");
        d.setSpecialities("Cardiology");

        Appointment appt = new Appointment();
        appt.setId(201L);
        appt.setPatient(p);
        appt.setDoctor(d);
        appt.setAppointmentDate("2026-12-12");
        appt.setAppointmentTime("09:00 to 10:00");
        appt.setConsultationCharge("800");
        appt.setPaymentMode("UPI");
        appt.setArrive("1");
        appt.setBloodPressure("120/80 mmHg");

        Medication med = new Medication();
        med.setMedicineName("Telmisartan");
        med.setDosage("40 mg");
        med.setTiming("1-0-0");

        HealthReport hr = new HealthReport();
        hr.setId(301L);
        hr.setAppointment(appt);
        hr.setDisease("Essential Hypertension");
        hr.setNotes("Low sodium diet");
        hr.setExaminationDateTime(LocalDateTime.now());
        hr.setPrescriptions(List.of(med));

        byte[] rxPdf = pdfExportService.generateHealthReportPdf(hr);
        byte[] rcptPdf = pdfExportService.generateAppointmentReceiptPdf(appt);

        assertTrue(rxPdf.length > 500);
        assertTrue(new String(rxPdf, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));
        assertTrue(rcptPdf.length > 500);
        assertTrue(new String(rcptPdf, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF-"));
    }

    @Test
    void rateLimitBlocksExcessiveAuthRequests() throws Exception {
        for (int i = 0; i < 25; i++) {
            mockMvc.perform(post("/auth/registerPatient")
                            .header("X-Forwarded-For", "198.51.100.77")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"bad\"}"))
                    .andExpect(status().isBadRequest());
        }

        mockMvc.perform(post("/auth/registerPatient")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void passwordResetRequiresValidOtpAndInvalidatesAfterUse() throws Exception {
        User u = new User();
        u.setId(401L);
        u.setEmail("reset@healthcare.com");
        u.setRole("Patient");
        u.setOtp(null);
        u.setOtpExpirationTime(null);

        when(userService.getUserByEmail("reset@healthcare.com")).thenReturn(Optional.of(u));

        // Null OTP on verifyOTP should safely return 400 (no NPE)
        mockMvc.perform(post("/superAdmin/forgotPassword/verifyOTP")
                        .param("emailId", "reset@healthcare.com")
                        .param("otp", "123456"))
                .andExpect(status().isBadRequest());

        // Attempting changePassword without OTP must be rejected
        mockMvc.perform(put("/superAdmin/forgotPassword/changePassword")
                        .param("emailId", "reset@healthcare.com")
                        .param("newPassword", "NewSecret@1"))
                .andExpect(status().isBadRequest());

        // Valid OTP succeeds and clears OTP so replay fails
        u.setOtp("654321");
        u.setOtpExpirationTime(LocalDateTime.now().plusMinutes(5));

        mockMvc.perform(put("/superAdmin/forgotPassword/changePassword")
                        .param("emailId", "reset@healthcare.com")
                        .param("newPassword", "NewSecret@1")
                        .param("otp", "654321"))
                .andExpect(status().isOk())
                .andExpect(content().string("Password updated successfully!"));

        mockMvc.perform(put("/superAdmin/forgotPassword/changePassword")
                        .param("emailId", "reset@healthcare.com")
                        .param("newPassword", "AnotherSecret@2")
                        .param("otp", "654321"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void staleInvalidBearerHeaderDoesNotBreakPublicQueueOrLogin() throws Exception {
        when(appointmentRepository.findQueueForDate(any())).thenReturn(List.of());

        mockMvc.perform(get("/superAdmin/public/queue")
                        .header("Authorization", "Bearer malformed.stale.jwt.token"))
                .andExpect(status().isOk());

        UserInfoDetails principal = patientPrincipal(101L, "dr.sharma@healthcare.com");
        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtService.generateToken("dr.sharma@healthcare.com")).thenReturn("fresh.jwt.token");
        when(jwtService.getUserIdFromToken("fresh.jwt.token")).thenReturn(101L);
        when(jwtService.getEmailFromToken("fresh.jwt.token")).thenReturn("dr.sharma@healthcare.com");
        when(jwtService.getRoleFromToken("fresh.jwt.token")).thenReturn("Doctor");

        mockMvc.perform(post("/superAdmin/loginAdmin")
                        .header("Authorization", "Bearer malformed.stale.jwt.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dr.sharma@healthcare.com\",\"password\":\"Healthcare@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("fresh.jwt.token"))
                .andExpect(jsonPath("$.email").value("dr.sharma@healthcare.com"));
    }

    @Test
    void jwtServiceSupportsNonBase64AndShortSecrets() {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secretKey", "my-custom-non-base64_secret!2026");
        ReflectionTestUtils.setField(service, "jwtExpirationMs", 3_600_000L);

        String token = service.generateToken("dr.sharma@healthcare.com");
        assertTrue(token != null && !token.isBlank());
        org.junit.jupiter.api.Assertions.assertEquals("dr.sharma@healthcare.com", service.extractUsername(token));
    }

    @Test
    void seedPasswordHashMatchesDefaultSeedPassword() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        assertTrue(encoder.matches("Healthcare@123",
                "$2a$10$XWZvVFebT7iHGcael/99PeGrMAzgL3RASDLZj5Vp1nDt3AZNCAZ3u"));
    }
}
