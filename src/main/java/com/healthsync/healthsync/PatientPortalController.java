package com.healthsync.healthsync;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.healthsync.healthsync.entity.Appointment;
import com.healthsync.healthsync.entity.CareTask;
import com.healthsync.healthsync.entity.Patient;
import com.healthsync.healthsync.entity.User;
import com.healthsync.healthsync.repository.AppointmentRepository;
import com.healthsync.healthsync.repository.CareTaskRepository;
import com.healthsync.healthsync.repository.PatientRepository;
import com.healthsync.healthsync.repository.UserRepository;

@Controller
public class PatientPortalController {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final CareTaskRepository careTaskRepository;

    public PatientPortalController(
            UserRepository userRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            CareTaskRepository careTaskRepository) {

        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.careTaskRepository = careTaskRepository;
    }

    // Find the patient record associated with the logged-in account.
    private Patient getLoggedInPatient(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "User account not found."));

        return patientRepository.findAll().stream()
                .filter(patient ->
                        patient.getFullName() != null
                        && user.getFullName() != null
                        && patient.getFullName().trim()
                                .equalsIgnoreCase(
                                        user.getFullName().trim()))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No patient record is linked to this account."));
    }

    // Display the patient's appointments.
    @GetMapping("/patient/appointments")
    public String patientAppointments(
            Authentication authentication,
            Model model) {

        Patient patient = getLoggedInPatient(authentication);

        List<Appointment> appointments =
                appointmentRepository
                        .findByPatient_IdOrderByAppointmentDateTimeAsc(
                                patient.getId());

        model.addAttribute("patient", patient);
        model.addAttribute("appointments", appointments);
        model.addAttribute("currentDateTime", LocalDateTime.now());

        return "patient-appointments";
    }

    // Display patient information.
    @GetMapping("/patient/information")
    public String information(
            Authentication authentication,
            Model model) {

        Patient patient = getLoggedInPatient(authentication);

        model.addAttribute("patient", patient);

        return "patient-information";
    }

    // Display the patient's care updates.
    @GetMapping("/patient/care-updates")
    public String careUpdates(
            Authentication authentication,
            Model model) {

        Patient patient = getLoggedInPatient(authentication);

        List<CareTask> tasks = careTaskRepository.findAll()
                .stream()
                .filter(task ->
                        task.getPatient() != null
                        && task.getPatient().getId()
                                .equals(patient.getId()))
                .toList();

        model.addAttribute("patient", patient);
        model.addAttribute("tasks", tasks);

        return "patient-care-updates";
    }
}