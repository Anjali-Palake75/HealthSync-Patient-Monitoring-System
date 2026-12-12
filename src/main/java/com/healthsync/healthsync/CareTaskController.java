
package com.healthsync.healthsync;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.healthsync.healthsync.entity.CareTask;
import com.healthsync.healthsync.entity.Patient;
import com.healthsync.healthsync.entity.User;
import com.healthsync.healthsync.repository.CareTaskRepository;
import com.healthsync.healthsync.repository.PatientRepository;
import com.healthsync.healthsync.repository.UserRepository;

@Controller
public class CareTaskController {

    private final CareTaskRepository careTaskRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    private static final Set<String> ALLOWED_STATUSES =
            Set.of("PENDING", "IN_PROGRESS", "COMPLETED");

    public CareTaskController(
            CareTaskRepository careTaskRepository,
            PatientRepository patientRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.careTaskRepository = careTaskRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // ---------------------------------------------------------
    // DOCTOR: VIEW ALL CARE TASKS
    // URL: /doctor/tasks
    // ---------------------------------------------------------

    @GetMapping("/doctor/tasks")
    public String doctorTasks(Model model) {

        List<CareTask> tasks =
                careTaskRepository.findAllByOrderByDueDateAsc();

        model.addAttribute("tasks", tasks);
        model.addAttribute(
                "totalTasks", careTaskRepository.count());

        model.addAttribute(
                "pendingTasks",
                careTaskRepository.countByStatus("PENDING"));

        model.addAttribute(
                "inProgressTasks",
                careTaskRepository.countByStatus("IN_PROGRESS"));

        model.addAttribute(
                "completedTasks",
                careTaskRepository.countByStatus("COMPLETED"));

        return "doctor-tasks";
    }

    // ---------------------------------------------------------
    // DOCTOR: OPEN ASSIGN-TASK FORM
    // URL: /doctor/tasks/new
    // ---------------------------------------------------------

    @GetMapping("/doctor/tasks/new")
    public String showAssignTaskForm(Model model) {

        model.addAttribute(
                "patients", patientRepository.findAll());

        List<User> nurses = userRepository.findAll()
                .stream()
                .filter(user ->
                        "NURSE".equalsIgnoreCase(user.getRole()))
                .toList();

        model.addAttribute("nurses", nurses);
        model.addAttribute("today", LocalDate.now());

        return "assign-task";
    }

    // ---------------------------------------------------------
    // DOCTOR: SAVE TASK AND NOTIFY ASSIGNED NURSE
    // URL: POST /doctor/tasks
    // ---------------------------------------------------------

    @PostMapping("/doctor/tasks")
    public String createTask(
            @RequestParam("patientId") Long patientId,
            @RequestParam("nurseId") Long nurseId,
            @RequestParam("description") String description,
            @RequestParam("dueDate") LocalDate dueDate,
            RedirectAttributes redirectAttributes) {

        String cleanDescription =
                description == null ? "" : description.trim();

        if (cleanDescription.isEmpty()
                || cleanDescription.length() > 1000) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Enter a task description of 1 to 1000 characters.");

            return "redirect:/doctor/tasks/new";
        }

        if (dueDate == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please select a due date.");

            return "redirect:/doctor/tasks/new";
        }

        Patient patient = patientRepository.findById(patientId)
                .orElse(null);

        User nurse = userRepository.findById(nurseId)
                .orElse(null);

        if (patient == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "The selected patient was not found.");

            return "redirect:/doctor/tasks/new";
        }

        if (nurse == null
                || !"NURSE".equalsIgnoreCase(nurse.getRole())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Please select a valid nurse account.");

            return "redirect:/doctor/tasks/new";
        }

        CareTask task = new CareTask();

        task.setPatient(patient);
        task.setAssignedNurse(nurse);
        task.setDescription(cleanDescription);
        task.setDueDate(dueDate);
        task.setStatus("PENDING");

        // First, save the task in MySQL.
        CareTask savedTask = careTaskRepository.save(task);

        // Then, create a persistent notification and send an SSE event.
        notificationService.createTaskAssignedNotification(savedTask);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Care task assigned to "
                        + nurse.getFullName()
                        + " successfully. A notification has been created.");

        return "redirect:/doctor/tasks";
    }

    // ---------------------------------------------------------
    // NURSE: VIEW ONLY TASKS ASSIGNED TO THE LOGGED-IN NURSE
    // URL: /nurse/tasks
    // ---------------------------------------------------------

    @GetMapping("/nurse/tasks")
    public String nurseTasks(
            Authentication authentication,
            Model model) {

        String email = authentication.getName();

        User nurse = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Logged-in nurse account was not found."));

        List<CareTask> tasks =
                careTaskRepository
                        .findByAssignedNurse_EmailOrderByDueDateAsc(
                                nurse.getEmail());

        model.addAttribute("nurse", nurse);
        model.addAttribute("tasks", tasks);

        model.addAttribute(
                "pendingTasks",
                tasks.stream()
                        .filter(task ->
                                "PENDING".equals(task.getStatus()))
                        .count());

        model.addAttribute(
                "inProgressTasks",
                tasks.stream()
                        .filter(task ->
                                "IN_PROGRESS".equals(task.getStatus()))
                        .count());

        model.addAttribute(
                "completedTasks",
                tasks.stream()
                        .filter(task ->
                                "COMPLETED".equals(task.getStatus()))
                        .count());

        return "nurse-tasks";
    }

    // ---------------------------------------------------------
    // NURSE: UPDATE THE STATUS OF THEIR OWN TASK
    // URL: POST /nurse/tasks/{id}/status
    // ---------------------------------------------------------

    @PostMapping("/nurse/tasks/{id}/status")
    public String updateTaskStatus(
            @PathVariable("id") Long id,
            @RequestParam("status") String status,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (status == null || !ALLOWED_STATUSES.contains(status)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Invalid task status.");

            return "redirect:/nurse/tasks";
        }

        CareTask task = careTaskRepository.findById(id)
                .orElse(null);

        if (task == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Task not found.");

            return "redirect:/nurse/tasks";
        }

        String loggedInEmail = authentication.getName();

        String assignedNurseEmail =
                task.getAssignedNurse().getEmail();

        if (!loggedInEmail.equalsIgnoreCase(
                assignedNurseEmail)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "You are not authorized to update this task.");

            return "redirect:/nurse/tasks";
        }

        task.setStatus(status);
        careTaskRepository.save(task);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Task status updated to "
                        + status.replace("_", " ") + ".");

        return "redirect:/nurse/tasks";
    }
}
