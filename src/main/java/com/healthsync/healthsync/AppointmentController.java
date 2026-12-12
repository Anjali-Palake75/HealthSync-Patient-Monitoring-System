package com.healthsync.healthsync;

import com.healthsync.healthsync.dto.AppointmentForm;
import com.healthsync.healthsync.entity.Appointment;
import com.healthsync.healthsync.entity.Patient;
import com.healthsync.healthsync.repository.AppointmentRepository;
import com.healthsync.healthsync.repository.PatientRepository;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/doctor/appointments")
public class AppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;

    public AppointmentController(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository) {

        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
    }

    // Display appointments in chronological order.
    @GetMapping
    public String viewAppointments(Model model) {

        model.addAttribute(
                "appointments",
                appointmentRepository
                        .findAllByOrderByAppointmentDateTimeAsc());

        return "appointments";
    }

    // Display the add appointment form.
    @GetMapping("/add")
    public String showAddForm(Model model) {

        model.addAttribute("appointmentForm", new AppointmentForm());
        model.addAttribute("patients", patientRepository.findAll());

        return "add-appointment";
    }

    // Save a new appointment.
    @PostMapping("/add")
    public String addAppointment(
            @Valid @ModelAttribute("appointmentForm")
            AppointmentForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        Patient patient = null;

        if (form.getPatientId() != null) {
            patient = patientRepository
                    .findById(form.getPatientId())
                    .orElse(null);

            if (patient == null) {
                bindingResult.rejectValue(
                        "patientId",
                        "invalid.patient",
                        "Selected patient was not found.");
            }
        } else {
            bindingResult.rejectValue(
                    "patientId",
                    "required.patient",
                    "Please select a patient.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("patients", patientRepository.findAll());
            return "add-appointment";
        }

        Appointment appointment = new Appointment();

        appointment.setPatient(patient);
        appointment.setAppointmentDateTime(
                form.getAppointmentDateTime());
        appointment.setReason(form.getReason().trim());
        appointment.setStatus(form.getStatus());

        appointmentRepository.save(appointment);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Appointment scheduled successfully!");

        return "redirect:/doctor/appointments";
    }

    // Display the edit form.
    @GetMapping("/edit/{id}")
    public String showEditForm(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        Appointment appointment = appointmentRepository
                .findById(id)
                .orElse(null);

        if (appointment == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Appointment was not found.");

            return "redirect:/doctor/appointments";
        }

        AppointmentForm form = new AppointmentForm();

        form.setPatientId(appointment.getPatient().getId());
        form.setAppointmentDateTime(
                appointment.getAppointmentDateTime());
        form.setReason(appointment.getReason());
        form.setStatus(appointment.getStatus());

        model.addAttribute("appointmentForm", form);
        model.addAttribute("appointmentId", appointment.getId());
        model.addAttribute("patients", patientRepository.findAll());

        return "edit-appointment";
    }

    // Update an existing appointment.
    @PostMapping("/edit/{id}")
    public String updateAppointment(
            @PathVariable Long id,
            @Valid @ModelAttribute("appointmentForm")
            AppointmentForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        Appointment appointment = appointmentRepository
                .findById(id)
                .orElse(null);

        if (appointment == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Appointment was not found.");

            return "redirect:/doctor/appointments";
        }

        Patient patient = null;

        if (form.getPatientId() != null) {
            patient = patientRepository
                    .findById(form.getPatientId())
                    .orElse(null);

            if (patient == null) {
                bindingResult.rejectValue(
                        "patientId",
                        "invalid.patient",
                        "Selected patient was not found.");
            }
        } else {
            bindingResult.rejectValue(
                    "patientId",
                    "required.patient",
                    "Please select a patient.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("appointmentId", id);
            model.addAttribute("patients", patientRepository.findAll());

            return "edit-appointment";
        }

        appointment.setPatient(patient);
        appointment.setAppointmentDateTime(
                form.getAppointmentDateTime());
        appointment.setReason(form.getReason().trim());
        appointment.setStatus(form.getStatus());

        appointmentRepository.save(appointment);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Appointment updated successfully!");

        return "redirect:/doctor/appointments";
    }

    // Allow the doctor to mark a scheduled appointment completed
    // or cancelled.
    @PostMapping("/status/{id}")
    public String updateAppointmentStatus(
            @PathVariable Long id,
            @RequestParam("status") String newStatus,
            RedirectAttributes redirectAttributes) {

        // Only these status changes are permitted by this action.
        if (!"COMPLETED".equals(newStatus)
                && !"CANCELLED".equals(newStatus)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Invalid appointment status.");

            return "redirect:/doctor/appointments";
        }

        Appointment appointment = appointmentRepository
                .findById(id)
                .orElse(null);

        if (appointment == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Appointment was not found.");

            return "redirect:/doctor/appointments";
        }

        // Prevent changing an appointment that is already completed
        // or cancelled through this action.
        if (!"SCHEDULED".equalsIgnoreCase(appointment.getStatus())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Only scheduled appointments can have their status changed.");

            return "redirect:/doctor/appointments";
        }

        appointment.setStatus(newStatus);
        appointmentRepository.save(appointment);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Appointment status updated to " + newStatus + ".");

        return "redirect:/doctor/appointments";
    }

    // Delete an appointment.
    @PostMapping("/delete/{id}")
    public String deleteAppointment(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        if (appointmentRepository.existsById(id)) {

            appointmentRepository.deleteById(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Appointment deleted successfully!");

        } else {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Appointment was not found.");
        }

        return "redirect:/doctor/appointments";
    }
}