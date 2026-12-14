package com.HealthcareManagement.Controller;


import com.HealthcareManagement.Model.*;
import com.HealthcareManagement.Repository.AdminRepository;
import com.HealthcareManagement.Repository.AppointmentRepository;
import com.HealthcareManagement.Repository.DoctorRepository;
import com.HealthcareManagement.Repository.HealthReportRepository;
import com.HealthcareManagement.Repository.PatientRepository;
import com.HealthcareManagement.Repository.UserRepository;
import com.HealthcareManagement.Service.AccessControlService;
import com.HealthcareManagement.Service.AuditLogService;
import com.HealthcareManagement.Service.EmailService;
import com.HealthcareManagement.Service.StorageService;
import com.HealthcareManagement.Service.impl.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;


@RestController
@RequestMapping("/superAdmin")
@Api(value = "Super Admin Controller", tags = "Super Admin Controller", description = "APIs for super-admin-related operations")
public class SuperAdminController {

    @Autowired
    SuperAdminServiceImpl superAdminService;
    @Autowired
    ReceptionistServiceImpl receptionistService;
    @Autowired
    DoctorServiceImpl doctorService;

    @Autowired
    PatientServiceImpl patientService;
    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private StorageService service;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private HealthReportRepository healthReportRepository;

    @Autowired
    private AccessControlService accessControlService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private UserServiceImpl userService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();


    @PostMapping(value="/auth/registerUsers")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin', 'Receptionist')")
    @ApiOperation(value = "Register a new user", notes = "Registers a new user with the provided details.")
    public ResponseEntity<String> register(@RequestBody UserDTO userDTO){
        try{
            return superAdminService.registration(userDTO);
        }catch(Exception e){
            e.printStackTrace();
            throw e;
        }
    }

    @PostMapping(value="/auth/registerDoctors",consumes = "multipart/form-data")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin', 'Receptionist')")
    public ResponseEntity<?> registerDoctors(@RequestParam("userDTOString") String userDTOString, @RequestParam("image") MultipartFile file) throws IOException {
        ObjectMapper objectMapper = new ObjectMapper();
        UserDTO userDTO = objectMapper.readValue(userDTOString, UserDTO.class);
        return superAdminService.registrationDoctor(userDTO,file);
    }

    @GetMapping("/auth/registerDoctors/{name}")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin', 'Receptionist')")
    public ResponseEntity<?>  getImageByName(@PathVariable("name") String name){
        byte[] image = superAdminService.getImage(name);

        return ResponseEntity.status(HttpStatus.OK)
                .contentType(MediaType.valueOf("image/png"))
                .body(image);
    }


    @PostMapping("/loginAdmin")
    public ResponseEntity<Map<String, Object>> login(@RequestBody AuthRequest authRequest){
        String rawEmail = authRequest.getEmail() != null ? authRequest.getEmail().trim() : "";
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(rawEmail, authRequest.getPassword()));
            if (authentication.isAuthenticated()) {
                String jwtToken = jwtService.generateToken(rawEmail);
                long userId = jwtService.getUserIdFromToken(jwtToken);
                String email=jwtService.getEmailFromToken(jwtToken);
                String role=jwtService.getRoleFromToken(jwtToken);
                System.out.println(userId);
                Map<String, Object> response = new HashMap<>();
                response.put("token", jwtToken);
                response.put("userId", userId);
                response.put("email",email);
                response.put("role",role);
                auditLogService.logAs(email, role, "LOGIN_SUCCESS", "User", String.valueOf(userId), "User signed in");
                return ResponseEntity.ok(response);
            } else {
                throw new BadCredentialsException("Invalid email or password!");
            }
        } catch (BadCredentialsException e) {
            auditLogService.logAs(authRequest.getEmail(), "Anonymous", "LOGIN_FAILED", "User", null, "Invalid credentials attempt");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Collections.singletonMap("error", "Authentication failed: " + e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Collections.singletonMap("error", "Error occurred during authentication. Please try again later."));
        }
    }

    @GetMapping("/getAdmin/{userId}")
    @PreAuthorize("hasAnyAuthority('SuperAdmin','Admin')")
    public ResponseEntity<?> getAdmin(@PathVariable Long userId) {
        accessControlService.assertSelfOrAdmin(userId);
        Optional<Admin> adminOptional = adminRepository.findByUserId(userId);
        if (adminOptional.isPresent()) {
            return ResponseEntity.ok(adminOptional.get());
        }
        Optional<User> userOptional = userRepository.findById(userId);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("name", "SuperAdmin".equals(user.getRole()) ? "Super Admin" : "Admin");
            fallback.put("email", user.getEmail());
            fallback.put("role", user.getRole());
            return ResponseEntity.ok(fallback);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/getReceptionist/{userId}")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public ResponseEntity<?> getReceptionist(@PathVariable Long userId) {
        accessControlService.assertSelfOrAdmin(userId);
        Receptionist receptionist = receptionistService.getReceptionistByUserId(userId);
        if (receptionist != null) {
            return new ResponseEntity<>(receptionist, HttpStatus.OK);
        }
        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    @GetMapping("/getPatient/{userId}")
    @PreAuthorize("hasAnyAuthority('SuperAdmin','Admin','Patient','Receptionist','Doctor')")
    public ResponseEntity<?> getPatient(@PathVariable Long userId) {
        Patient patient = patientService.getPatientByUserId(userId);
        if (patient != null) {
            accessControlService.assertPatientRecordAccess(patient);
            return new ResponseEntity<>(patient, HttpStatus.OK);
        }
        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    @GetMapping("/auth/getUsers")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin')")
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        return new ResponseEntity<>(users,HttpStatus.OK);
    }

    @PutMapping("/auth/users/{userId}/status")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin')")
    public ResponseEntity<?> updateUserStatus(@PathVariable Long userId, @RequestParam("enabled") boolean enabled) {
        Long currentUserId = accessControlService.getCurrentUserId();
        if (currentUserId.equals(userId) && !enabled) {
            return ResponseEntity.badRequest().body(Map.of("message", "You cannot disable your own account"));
        }
        Optional<User> optionalUser = userRepository.findById(userId);
        if (optionalUser.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        User targetUser = optionalUser.get();
        if ("SuperAdmin".equals(targetUser.getRole())) {
            if (!accessControlService.hasAnyRole("SuperAdmin")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("message", "Only a SuperAdmin can change another SuperAdmin's status"));
            }
            if (!enabled) {
                long activeSuperAdmins = userRepository.findAll().stream()
                        .filter(u -> "SuperAdmin".equals(u.getRole()) && !Boolean.FALSE.equals(u.getEnabled()))
                        .count();
                if (activeSuperAdmins <= 1) {
                    return ResponseEntity.badRequest()
                            .body(Map.of("message", "Cannot disable the last active SuperAdmin"));
                }
            }
        }
        targetUser.setEnabled(enabled);
        targetUser.setUpdatedTime(LocalDateTime.now());
        userRepository.save(targetUser);
        auditLogService.log("USER_STATUS_UPDATED", "User", String.valueOf(userId),
                (enabled ? "Enabled" : "Disabled") + " account " + targetUser.getEmail());
        return ResponseEntity.ok(Map.of("message", "User status updated", "enabled", enabled));
    }

    @GetMapping("/auth/auditLogs")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin')")
    public ResponseEntity<List<AuditLog>> getAuditLogs() {
        return ResponseEntity.ok(auditLogService.getRecentLogs());
    }

    @GetMapping("/auth/analytics")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin')")
    public ResponseEntity<Map<String, Object>> getAnalytics() {
        List<User> users = userService.getAllUsers();
        List<Appointment> appointments = appointmentRepository.findAllWithDetails();
        long totalDoctors = doctorRepository.count();
        long totalPatients = patientRepository.count();
        long totalHealthReports = healthReportRepository.count();

        Map<String, Long> usersByRole = new LinkedHashMap<>();
        for (User u : users) {
            String role = u.getRole() != null ? u.getRole() : "Unknown";
            usersByRole.put(role, usersByRole.getOrDefault(role, 0L) + 1);
        }

        Map<String, Long> appointmentsByStatus = new LinkedHashMap<>();
        appointmentsByStatus.put("Arrived", 0L);
        appointmentsByStatus.put("Pending", 0L);
        appointmentsByStatus.put("Cancelled", 0L);

        Map<String, Long> appointmentsByDepartment = new LinkedHashMap<>();
        Map<String, Double> revenueByDepartment = new LinkedHashMap<>();
        double totalRevenue = 0.0;

        for (Appointment appt : appointments) {
            String arrive = appt.getArrive();
            if ("1".equals(arrive)) {
                appointmentsByStatus.put("Arrived", appointmentsByStatus.get("Arrived") + 1);
            } else if ("-1".equals(arrive)) {
                appointmentsByStatus.put("Cancelled", appointmentsByStatus.get("Cancelled") + 1);
            } else {
                appointmentsByStatus.put("Pending", appointmentsByStatus.get("Pending") + 1);
            }

            if (!"-1".equals(arrive)) {
                String dept = (appt.getDoctor() != null && appt.getDoctor().getDepartment() != null)
                        ? appt.getDoctor().getDepartment()
                        : "General";
                appointmentsByDepartment.put(dept, appointmentsByDepartment.getOrDefault(dept, 0L) + 1);

                double charge = 0.0;
                if (appt.getConsultationCharge() != null && !"N/A".equalsIgnoreCase(appt.getConsultationCharge())) {
                    try {
                        charge = Double.parseDouble(appt.getConsultationCharge());
                    } catch (NumberFormatException ignored) {
                    }
                }
                totalRevenue += charge;
                revenueByDepartment.put(dept, revenueByDepartment.getOrDefault(dept, 0.0) + charge);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalUsers", users.size());
        result.put("totalDoctors", totalDoctors);
        result.put("totalPatients", totalPatients);
        result.put("totalAppointments", appointments.size());
        result.put("totalHealthReports", totalHealthReports);
        result.put("totalRevenue", Math.round(totalRevenue * 100.0) / 100.0);
        result.put("usersByRole", usersByRole);
        result.put("appointmentsByStatus", appointmentsByStatus);
        result.put("appointmentsByDepartment", appointmentsByDepartment);
        result.put("revenueByDepartment", revenueByDepartment);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/public/queue")
    public ResponseEntity<List<Map<String, Object>>> getPublicOpdQueue() {
        String today = java.time.LocalDate.now().toString();
        List<Appointment> todaysQueue = appointmentRepository.findQueueForDate(today);
        List<Long> ids = todaysQueue.stream().map(Appointment::getId).toList();
        Set<Long> completedIds = ids.isEmpty()
                ? Collections.emptySet()
                : new HashSet<>(healthReportRepository.findReportedAppointmentIds(ids));

        List<Map<String, Object>> queueItems = new ArrayList<>();
        for (Appointment appt : todaysQueue) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("token", "APT-" + appt.getId());
            item.put("initials", toInitials(appt.getPatient() != null ? appt.getPatient().getName() : ""));
            item.put("doctorName", appt.getDoctor() != null ? appt.getDoctor().getName() : "-");
            item.put("department", appt.getDoctor() != null ? appt.getDoctor().getDepartment() : "General");
            item.put("appointmentTime", appt.getAppointmentTime());
            String status = completedIds.contains(appt.getId())
                    ? "Completed"
                    : ("1".equals(appt.getArrive()) ? "Arrived" : "Scheduled");
            item.put("status", status);
            queueItems.add(item);
        }
        return ResponseEntity.ok(queueItems);
    }

    private String toInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "P.";
        }
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                sb.append(Character.toUpperCase(part.charAt(0))).append(". ");
            }
        }
        return sb.toString().trim();
    }

    @GetMapping("/getAllDoctorsWithImages")
    public ResponseEntity<List<Doctor>> getAllDoctorsWithImages() {
        List<Doctor> doctors = doctorService.getAllDoctorsWithImages();
        return ResponseEntity.ok(doctors);
    }

    @GetMapping("/getDoctors")
    public ResponseEntity<List<Doctor>> getDoctors() {
        try {
            List<Doctor> doctors = doctorService.getAllDoctors();
            return new ResponseEntity<>(doctors, HttpStatus.OK);
        } catch (Exception e) {
            // Log the error
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }


    @PostMapping("/auth/sendMail/{mailId}")
    @PreAuthorize("hasAuthority('Doctor')")
    public String sendEmail(@PathVariable String mailId, @RequestBody Mail mail) {
        superAdminService.sendMail(mailId,mail);
        return "Mail sent successfully!!!";
    }

    @PostMapping("/auth/registerPatient")
    @PreAuthorize("hasAnyAuthority('SuperAdmin', 'Admin', 'Receptionist')")
    public ResponseEntity<String> registerPatient(@RequestBody PatientDTO patientDTO){
        try{
            return superAdminService.registerPatient(patientDTO);
        }catch(Exception e){
            e.printStackTrace();
            throw e;
        }
    }

    @PostMapping("/forgotPassword/SendOTP/{emailId}")
    public String sendOtp(@PathVariable String emailId){
        Optional<User> userOptional = userService.getUserByEmail(emailId);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            String otp = generateOTP();

            // Set OTP and expiration time
            user.setOtp(otp);
            LocalDateTime now = LocalDateTime.now();
            user.setOtpCreationTime(now);
            user.setOtpExpirationTime(now.plusMinutes(10)); // OTP valid for 10 minutes

            userService.saveOTP(user); // Save the user with the new OTP details

            Mail mail = new Mail();
            mail.setTo(emailId);
            mail.setSubject("Your OTP for password reset");
            mail.setMessage("Your OTP is: " + otp);
            superAdminService.sendMail(emailId,mail);
            auditLogService.logAs(emailId, "Anonymous", "PASSWORD_RESET_OTP_SENT", "User",
                    String.valueOf(user.getId()), "Password reset OTP dispatched");
            return "OTP sent successfully!!!";
        } else {
            return "User with email ID " + emailId + " does not exist!";
        }
    }

    @PostMapping("/forgotPassword/verifyOTP")
    public ResponseEntity<String> verifyOtp(@RequestParam String emailId, @RequestParam String otp) {
        Optional<User> userOptional = userService.getUserByEmail(emailId);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            if (isOtpValid(user, otp)) {
                return ResponseEntity.ok("OTP verified successfully!");
            } else {
                return ResponseEntity.badRequest().body("Invalid or expired OTP!");
            }
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("User with email ID " + emailId + " does not exist!");
        }
    }

    @PutMapping("/forgotPassword/changePassword")
    public ResponseEntity<String> updatePassword(
            @RequestParam String emailId,
            @RequestParam String newPassword,
            @RequestParam(required = false) String otp) {
        Optional<User> userOptional = userService.getUserByEmail(emailId);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("User with email ID " + emailId + " does not exist!");
        }
        User user = userOptional.get();
        if (!isOtpValid(user, otp)) {
            auditLogService.logAs(emailId, "Anonymous", "PASSWORD_RESET_REJECTED", "User",
                    String.valueOf(user.getId()), "Missing, invalid, or expired OTP on password reset");
            return ResponseEntity.badRequest().body("Invalid or expired OTP!");
        }
        if (newPassword == null || newPassword.length() < 6) {
            return ResponseEntity.badRequest().body("Password must be at least 6 characters");
        }
        String encryptedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encryptedPassword);
        user.setOtp(null);
        user.setOtpExpirationTime(null);
        user.setUpdatedTime(LocalDateTime.now());
        userService.saveUser(user);
        auditLogService.logAs(user.getEmail(), user.getRole(), "PASSWORD_RESET_COMPLETED", "User",
                String.valueOf(user.getId()), "Password updated via verified OTP");
        return ResponseEntity.ok("Password updated successfully!");
    }

    private boolean isOtpValid(User user, String otp) {
        return user.getOtp() != null
                && otp != null
                && user.getOtpExpirationTime() != null
                && user.getOtp().equals(otp.trim())
                && LocalDateTime.now().isBefore(user.getOtpExpirationTime());
    }

    private String generateOTP() {
        int otp = 100000 + SECURE_RANDOM.nextInt(900000);
        return String.valueOf(otp);
    }
}
