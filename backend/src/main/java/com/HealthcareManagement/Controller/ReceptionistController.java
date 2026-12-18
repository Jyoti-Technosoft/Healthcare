package com.HealthcareManagement.Controller;

import com.HealthcareManagement.Model.*;
import com.HealthcareManagement.Repository.AppointmentRepository;
import com.HealthcareManagement.Repository.DoctorLeaveRepository;
import com.HealthcareManagement.Service.AuditLogService;
import com.HealthcareManagement.Service.ReceptionistService;
import io.swagger.annotations.Api;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/receptionist")
@Api(value = "Receptionist Controller", tags = "Receptionist Controller", description = "APIs for Receptionist-related operations")
public class ReceptionistController {

    @Autowired
    ReceptionistService receptionistService;

    @Autowired
    AppointmentRepository appointmentRepository;

    @Autowired
    DoctorLeaveRepository doctorLeaveRepository;

    @Autowired
    AuditLogService auditLogService;

    @PutMapping("/auth/updateReceptionistProfile/{userId}")
    @PreAuthorize("hasAuthority('Receptionist')")
    public ResponseEntity<String> UpdateProfile(@PathVariable Long userId, @RequestBody UserDTO userDTO, @RequestHeader("Authorization") String authHeader){
        try{
            return receptionistService.updateprofile(userId,userDTO);
        }catch (Exception e){
            e.printStackTrace();
            throw e;
        }
    }

    @GetMapping("/auth/searchPatient")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public List<Map<String, Object>> searchPatients(@RequestParam String query) {
        List<Object[]> resultList = receptionistService.searchPatients(query);
        return convertResultListToMapList(resultList);
    }
    private List<Map<String, Object>> convertResultListToMapList(List<Object[]> resultList) {
        List<Map<String, Object>> mapList = new ArrayList<>();
        for (Object[] row : resultList) {
            Map<String, Object> rowMap = new HashMap<>();
            rowMap.put("id", row[0]);
            rowMap.put("name", row[1]);
            rowMap.put("contact", row[2]);
            rowMap.put("gender", row[3]);
            rowMap.put("dateOfBirth", row[4]);
            rowMap.put("age", row[5]);
            rowMap.put("weight", row[6]);
            rowMap.put("height", row[7]);
            rowMap.put("address", row[8]);
            rowMap.put("createdById", row[9]);
            rowMap.put("createdByEmail", row[10]);
            rowMap.put("updatedById", row[11]);
            rowMap.put("updatedByEmail", row[12]);
            rowMap.put("createdTime", row[13]);
            rowMap.put("updatedTime", row[14]);
            rowMap.put("userId", row[15]);
            rowMap.put("userEmail", row[16]);
            mapList.add(rowMap);
        }
        return mapList;
    }

    @PostMapping("/auth/bookAppointment")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin','Patient')")
    public ResponseEntity<String> BookAppointment( @RequestBody UserDTO userDTO, @RequestHeader("Authorization") String authHeader){
        ResponseEntity<String> response = receptionistService.bookAppointment(userDTO);
        if (response.getStatusCode().is2xxSuccessful()) {
            auditLogService.log("APPOINTMENT_BOOKED", "Appointment", userDTO.getAppointmentDate(),
                    "Booked slot " + userDTO.getAppointmentTime() + " for doctor #" + userDTO.getDoctorId());
        }
        return response;
    }
    @GetMapping("/auth/availableSlots")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin','Patient')")
    public ResponseEntity<Map<String, Integer>> getAppointmentSlots(
            @RequestParam("doctorId") Long doctorId,
            @RequestParam("date") String date) {

        LocalDate appointmentDate = LocalDate.parse(date);

        // Fetch all booked time ranges for this doctor & date in a single query
        List<String> bookedTimes = appointmentRepository.findAppointmentTimesByDoctorIdAndDate(doctorId, date);

        // Initialize a map to store available slots for each hour
        TreeMap<String, Integer> availableSlotsMap = new TreeMap<>();

        // Iterate through each hour of the day from 09:00 to 16:00
        for (int hour = 9; hour < 17; hour++) {
            LocalTime startTime = LocalTime.of(hour, 0);
            LocalTime endTime = LocalTime.of(hour + 1, 0);

            String startTimeString = startTime.toString();
            String endTimeString = endTime.toString();
            String timeRange = startTimeString + " to " + endTimeString;

            int totalAppointmentsWithinHour = 0;
            for (String time : bookedTimes) {
                if (time != null && time.compareTo(startTimeString) >= 0 && time.compareTo(endTimeString) <= 0) {
                    totalAppointmentsWithinHour++;
                }
            }

            int remainingSlots = 20 - totalAppointmentsWithinHour;
            availableSlotsMap.put(timeRange, remainingSlots);
        }

        return ResponseEntity.ok(availableSlotsMap);
    }




    @GetMapping("/auth/patientConsultationCharge")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin','Patient')")
    public ResponseEntity<String> getConsultationCharge(@RequestParam("patientId") Long patientId,@RequestParam("doctorId") Long doctorId, @RequestParam("date") String appointmentDate) {
        try{
            return receptionistService.calculateConsultationCharge(patientId,doctorId,appointmentDate);
        }catch(Exception e){
            e.printStackTrace();
            throw e;
        }
    }

    @GetMapping("/auth/getAppointments/{userId}")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public List<Appointment> getAppointment(@PathVariable Long userId){
        try{
            return receptionistService.getAllAppointments(userId);
        }catch(Exception e){
            e.printStackTrace();
            throw e;
        }
    }
    @GetMapping("/auth/getAppointments")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public List<Appointment> getAllAppointments(){
        try{
            return receptionistService.getAllAppointments();
        }catch(Exception e){
            e.printStackTrace();
            throw e;
        }
    }

    @GetMapping("/auth/getDoctors")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin','Patient')")
    public List<Doctor> getAllDoctors(){
        try{
            return receptionistService.getAllDoctors();
        }catch(Exception e){
            e.printStackTrace();
            throw e;
        }
    }


    @GetMapping("/auth/allPatientsList")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public List<Patient> displayPatient() {
       return receptionistService.getAllPatients();
    }


    @PutMapping("/auth/todayAppointment")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public ResponseEntity<String> updateArrivalStatus(@RequestParam("appointmentIds") List<Long> appointmentIds) {
        List<Appointment> appointments = appointmentRepository.findAllById(appointmentIds);

        if (appointments.isEmpty()) {
            return new ResponseEntity<>("No appointments found", HttpStatus.NOT_FOUND);
        }
        appointments.forEach(appointment -> {
            appointment.setArrive("1");
            appointment.setUpdatedTime(java.time.LocalDateTime.now());
            appointmentRepository.save(appointment);
        });

        return new ResponseEntity<>("Arrival status updated successfully", HttpStatus.OK);
    }

    @PutMapping("/auth/updateAppointmentStatus/{appointmentId}")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public ResponseEntity<String> updateSingleAppointmentStatus(
            @PathVariable Long appointmentId,
            @RequestParam("arrive") String arrive) {
        if (!Arrays.asList("0", "1", "-1").contains(arrive)) {
            return ResponseEntity.badRequest().body("Invalid status value. Allowed values: 0, 1, -1");
        }
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Appointment not found");
        }
        Appointment appointment = optionalAppointment.get();
        appointment.setArrive(arrive);
        appointment.setUpdatedTime(java.time.LocalDateTime.now());
        appointmentRepository.save(appointment);
        auditLogService.log("APPOINTMENT_STATUS_UPDATED", "Appointment", String.valueOf(appointmentId),
                "Updated status to " + arrive);
        return ResponseEntity.ok("Appointment status updated successfully");
    }

    @PutMapping("/auth/recordVitals/{appointmentId}")
    @PreAuthorize("hasAnyAuthority('Receptionist','Doctor','Admin','SuperAdmin')")
    public ResponseEntity<?> recordVitals(
            @PathVariable Long appointmentId,
            @RequestBody UserDTO userDTO) {
        Optional<Appointment> optionalAppointment = appointmentRepository.findById(appointmentId);
        if (optionalAppointment.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Appointment not found"));
        }
        Appointment appointment = optionalAppointment.get();
        if (userDTO.getBloodPressure() != null) appointment.setBloodPressure(userDTO.getBloodPressure());
        if (userDTO.getTemperature() != null) appointment.setTemperature(userDTO.getTemperature());
        if (userDTO.getPulseRate() != null) appointment.setPulseRate(userDTO.getPulseRate());
        if (userDTO.getSpo2() != null) appointment.setSpo2(userDTO.getSpo2());
        if (userDTO.getChiefComplaint() != null) appointment.setChiefComplaint(userDTO.getChiefComplaint());
        appointment.setUpdatedTime(java.time.LocalDateTime.now());
        appointmentRepository.save(appointment);
        auditLogService.log("VITALS_RECORDED", "Appointment", String.valueOf(appointmentId), "Recorded triage vitals");
        return ResponseEntity.ok(Map.of("message", "Triage vitals recorded successfully"));
    }

    @GetMapping("/auth/getAllDoctorsLeaveRequest")
    @PreAuthorize("hasAnyAuthority('Receptionist','Admin','SuperAdmin')")
    public List<DoctorLeave> getAllDoctorsLeaveRequest(){
        try{
            return doctorLeaveRepository.findAllWithDetails();
        }catch(Exception e){
            e.printStackTrace();
            throw e;
        }
    }

}
