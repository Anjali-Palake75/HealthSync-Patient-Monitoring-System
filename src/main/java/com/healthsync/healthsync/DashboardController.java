package com.healthsync.healthsync;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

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
public class DashboardController {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final CareTaskRepository careTaskRepository;
    private final UserRepository userRepository;

    public DashboardController(
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            CareTaskRepository careTaskRepository,
            UserRepository userRepository) {

        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.careTaskRepository = careTaskRepository;
        this.userRepository = userRepository;
    }

    // =========================================================
    // DOCTOR DASHBOARD
    // =========================================================

    @GetMapping("/doctor/dashboard")
    public String doctorDashboard(Model model) {

        // Patient statistics.
        model.addAttribute(
                "totalPatients",
                patientRepository.count());

        // Appointment statistics.
        model.addAttribute(
                "totalAppointments",
                appointmentRepository.count());

        model.addAttribute(
                "scheduledAppointments",
                appointmentRepository.countByStatus("SCHEDULED"));

        model.addAttribute(
                "completedAppointments",
                appointmentRepository.countByStatus("COMPLETED"));

        model.addAttribute(
                "cancelledAppointments",
                appointmentRepository.countByStatus("CANCELLED"));

        // Display appointments in chronological order.
        List<Appointment> appointments =
                appointmentRepository
                        .findAllByOrderByAppointmentDateTimeAsc();

        model.addAttribute("appointments", appointments);

        // Nursing care statistics.
        model.addAttribute(
                "totalTasks",
                careTaskRepository.count());

        model.addAttribute(
                "pendingTasks",
                careTaskRepository.countByStatus("PENDING"));

        model.addAttribute(
                "inProgressTasks",
                careTaskRepository.countByStatus("IN_PROGRESS"));

        model.addAttribute(
                "completedTasks",
                careTaskRepository.countByStatus("COMPLETED"));

        return "doctor-dashboard";
    }

    // =========================================================
    // NURSE DASHBOARD
    // =========================================================

    @GetMapping("/nurse/dashboard")
    public String nurseDashboard(Model model) {
        return "nurse-dashboard";
    }

    // =========================================================
    // PATIENT DASHBOARD
    // =========================================================

    @GetMapping("/patient/dashboard")
    public String patientDashboard(
            Authentication authentication,
            Model model) {

        // 1. Get the logged-in user.
        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "User account not found."));

        // 2. Find the corresponding patient record.
        // This preserves the name-matching approach already
        // used in PatientPortalController.
        Patient patient = patientRepository.findAll()
                .stream()
                .filter(p ->
                        p.getFullName() != null
                        && user.getFullName() != null
                        && p.getFullName().trim()
                                .equalsIgnoreCase(
                                        user.getFullName().trim()))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No patient record is linked to this account."));

        LocalDateTime now = LocalDateTime.now();

        // 3. Retrieve this patient's appointments.
        List<Appointment> appointments =
                appointmentRepository
                        .findByPatient_IdOrderByAppointmentDateTimeAsc(
                                patient.getId());

        // 4. Identify upcoming appointments.
        List<Appointment> upcomingAppointments =
                appointments.stream()
                        .filter(a ->
                                a.getAppointmentDateTime() != null)
                        .filter(a ->
                                a.getAppointmentDateTime().isAfter(now))
                        .filter(a ->
                                !hasStatus(
                                        a.getStatus(),
                                        "CANCELLED"))
                        .filter(a ->
                                !hasStatus(
                                        a.getStatus(),
                                        "COMPLETED"))
                        .sorted(
                                Comparator.comparing(
                                        Appointment::getAppointmentDateTime))
                        .toList();

        // 5. Count completed appointments.
        long completedAppointmentCount =
                appointments.stream()
                        .filter(a ->
                                hasStatus(
                                        a.getStatus(),
                                        "COMPLETED"))
                        .count();

        // 6. Retrieve only this patient's care tasks.
        List<CareTask> careTasks =
                careTaskRepository.findAll()
                        .stream()
                        .filter(task ->
                                task.getPatient() != null
                                && task.getPatient().getId()
                                        .equals(patient.getId()))
                        .toList();

        // 7. Count pending and completed care tasks.
        long pendingCareTaskCount =
                careTasks.stream()
                        .filter(task ->
                                hasStatus(
                                        task.getStatus(),
                                        "PENDING"))
                        .count();

        long completedCareTaskCount =
                careTasks.stream()
                        .filter(task ->
                                hasStatus(
                                        task.getStatus(),
                                        "COMPLETED"))
                        .count();

        // 8. Pass patient details to the HTML page.
        model.addAttribute("patient", patient);

        // Appointment information.
        model.addAttribute("appointments", appointments);
        model.addAttribute(
                "appointmentCount",
                appointments.size());

        model.addAttribute(
                "upcomingAppointments",
                upcomingAppointments);

        model.addAttribute(
                "upcomingAppointmentCount",
                upcomingAppointments.size());

        model.addAttribute(
                "completedAppointmentCount",
                completedAppointmentCount);

        // The first upcoming appointment, or null.
        model.addAttribute(
                "nextAppointment",
                upcomingAppointments.isEmpty()
                        ? null
                        : upcomingAppointments.get(0));

        // Care-task information.
        model.addAttribute("careTasks", careTasks);

        model.addAttribute(
                "careTaskCount",
                careTasks.size());

        model.addAttribute(
                "pendingCareTaskCount",
                pendingCareTaskCount);

        model.addAttribute(
                "completedCareTaskCount",
                completedCareTaskCount);

        model.addAttribute("currentDateTime", now);

        return "patient-dashboard";
    }

    // =========================================================
    // STATUS COMPARISON
    // =========================================================

    private boolean hasStatus(
            String status,
            String expectedStatus) {

        return status != null
                && status.trim()
                        .toUpperCase(Locale.ROOT)
                        .equals(expectedStatus);
    }
}