package com.healthsync.healthsync;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.healthsync.healthsync.entity.Appointment;
import com.healthsync.healthsync.entity.Patient;
import com.healthsync.healthsync.entity.User;
import com.healthsync.healthsync.repository.AppointmentRepository;
import com.healthsync.healthsync.repository.PatientRepository;
import com.healthsync.healthsync.repository.UserRepository;

@Controller
public class PatientAppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;

    public PatientAppointmentController(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            UserRepository userRepository) {

        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
    }

    // Find the patient associated with the logged-in account.
    private Patient getLoggedInPatient(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("User account not found."));

        return patientRepository.findAll().stream()
                .filter(patient ->
                        patient.getFullName() != null
                        && user.getFullName() != null
                        && patient.getFullName().trim()
                                .equalsIgnoreCase(user.getFullName().trim()))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No patient record is linked to your account. "
                                + "Please contact the administrator."));
    }

    // Display the booking form.
    @GetMapping("/patient/appointments/book")
    public String showBookingForm() {
        return "patient-book-appointment";
    }

    // Save the appointment for the logged-in patient.
    @PostMapping("/patient/appointments/book")
    public String bookAppointment(
            Authentication authentication,
            @RequestParam("appointmentDateTime")
            LocalDateTime appointmentDateTime,
            @RequestParam("reason") String reason,
            Model model,
            RedirectAttributes redirectAttributes) {

        Patient patient = getLoggedInPatient(authentication);

        String trimmedReason = reason == null ? "" : reason.trim();

        // Validate the date and time.
        if (appointmentDateTime == null
                || !appointmentDateTime.isAfter(LocalDateTime.now())) {

            model.addAttribute(
                    "errorMessage",
                    "Please select a future appointment date and time.");

            model.addAttribute("reason", trimmedReason);

            return "patient-book-appointment";
        }

        // Validate the reason.
        if (trimmedReason.isBlank() || trimmedReason.length() > 500) {

            model.addAttribute(
                    "errorMessage",
                    "Please enter a reason between 1 and 500 characters.");

            model.addAttribute("appointmentDateTime", appointmentDateTime);
            model.addAttribute("reason", trimmedReason);

            return "patient-book-appointment";
        }

        Appointment appointment = new Appointment();

        // Use the logged-in patient's record, not a submitted patient ID.
        appointment.setPatient(patient);
        appointment.setAppointmentDateTime(appointmentDateTime);
        appointment.setReason(trimmedReason);

        // Patients cannot choose their own appointment status.
        appointment.setStatus("SCHEDULED");

        appointmentRepository.save(appointment);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your appointment has been booked successfully!");

        return "redirect:/patient/appointments";
    }
    
    
    @PostMapping("/patient/appointments/cancel/{id}")
    public String cancelAppointment(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Patient patient = getLoggedInPatient(authentication);

        Appointment appointment = appointmentRepository
                .findPatientAppointment(id, patient.getId())
                .orElse(null);

        if (appointment == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Appointment not found in your account.");

            return "redirect:/patient/appointments";
        }

        if (!"SCHEDULED".equalsIgnoreCase(appointment.getStatus())) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Only scheduled appointments can be cancelled.");

            return "redirect:/patient/appointments";
        }

        if (!appointment.getAppointmentDateTime()
                .isAfter(LocalDateTime.now())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Past appointments cannot be cancelled.");

            return "redirect:/patient/appointments";
        }

        appointment.setStatus("CANCELLED");
        appointmentRepository.save(appointment);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your appointment has been cancelled successfully.");

        return "redirect:/patient/appointments";
    }
}