package com.healthsync.healthsync;

import com.healthsync.healthsync.dto.PatientForm;
import com.healthsync.healthsync.entity.Patient;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/doctor/patients")
public class PatientController {

    private final PatientRepository patientRepository;

    public PatientController(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    // Display all patients
    @GetMapping
    public String viewPatients(Model model) {
        model.addAttribute("patients", patientRepository.findAll());
        return "patients";
    }

    // Display the Add Patient form
    @GetMapping("/add")
    public String showAddPatientForm(Model model) {
        model.addAttribute("patientForm", new PatientForm());
        return "add-patient";
    }

    // Save a new patient
    @PostMapping("/add")
    public String addPatient(
            @Valid @ModelAttribute("patientForm") PatientForm patientForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "add-patient";
        }

        Patient patient = new Patient();

        patient.setFullName(patientForm.getFullName().trim());
        patient.setAge(patientForm.getAge());
        patient.setGender(patientForm.getGender());
        patient.setContactNumber(patientForm.getContactNumber());
        patient.setMedicalInformation(patientForm.getMedicalInformation());

        patientRepository.save(patient);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Patient added successfully!");

        return "redirect:/doctor/patients";
    }

    // Display the Edit Patient form
    @GetMapping("/edit/{id}")
    public String showEditPatientForm(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        Patient patient = patientRepository.findById(id).orElse(null);

        if (patient == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Patient record was not found.");

            return "redirect:/doctor/patients";
        }

        PatientForm patientForm = new PatientForm();

        patientForm.setFullName(patient.getFullName());
        patientForm.setAge(patient.getAge());
        patientForm.setGender(patient.getGender());
        patientForm.setContactNumber(patient.getContactNumber());
        patientForm.setMedicalInformation(
                patient.getMedicalInformation());

        model.addAttribute("patientForm", patientForm);
        model.addAttribute("patientId", patient.getId());

        return "edit-patient";
    }

    // Update an existing patient
    @PostMapping("/edit/{id}")
    public String updatePatient(
            @PathVariable Long id,
            @Valid @ModelAttribute("patientForm") PatientForm patientForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        Patient patient = patientRepository.findById(id).orElse(null);

        if (patient == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Patient record was not found.");

            return "redirect:/doctor/patients";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("patientId", id);
            return "edit-patient";
        }

        patient.setFullName(patientForm.getFullName().trim());
        patient.setAge(patientForm.getAge());
        patient.setGender(patientForm.getGender());
        patient.setContactNumber(patientForm.getContactNumber());
        patient.setMedicalInformation(
                patientForm.getMedicalInformation());

        patientRepository.save(patient);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Patient details updated successfully!");

        return "redirect:/doctor/patients";
    }

    // Delete a patient
    @PostMapping("/delete/{id}")
    public String deletePatient(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        if (patientRepository.existsById(id)) {
            patientRepository.deleteById(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Patient record deleted successfully!");
        } else {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Patient record was not found.");
        }

        return "redirect:/doctor/patients";
    }
}