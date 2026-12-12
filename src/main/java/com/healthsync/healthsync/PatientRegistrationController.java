package com.healthsync.healthsync;

import java.util.List;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.healthsync.healthsync.entity.Patient;
import com.healthsync.healthsync.entity.User;
import com.healthsync.healthsync.repository.PatientRepository;
import com.healthsync.healthsync.repository.UserRepository;

@Controller
public class PatientRegistrationController {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;

    public PatientRegistrationController(
            UserRepository userRepository,
            PatientRepository patientRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Display the patient registration form.
    @GetMapping("/register")
    public String showRegistrationForm(Model model) {

        addFormValues(model, "", "", "", "", "", "");

        return "patient-register";
    }

    // Process patient registration.
    @PostMapping("/register")
    @Transactional
    public String registerPatient(
            @RequestParam(required = false) String fullName,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String password,
            @RequestParam(required = false) String age,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String contactNumber,
            @RequestParam(required = false) String medicalInformation,
            Model model) {

        // Clean submitted values.
        fullName = clean(fullName);
        email = clean(email).toLowerCase(Locale.ROOT);
        age = clean(age);
        gender = clean(gender);
        contactNumber = clean(contactNumber);
        medicalInformation = clean(medicalInformation);

        // Validate required fields.
        if (fullName.isBlank()
                || email.isBlank()
                || password == null
                || password.isBlank()
                || age.isBlank()
                || gender.isBlank()
                || contactNumber.isBlank()) {

            return showError(
                    model,
                    "Please fill in all required fields.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        // Validate email format.
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            return showError(
                    model,
                    "Please enter a valid email address.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        // Validate password length.
        if (password.length() < 8) {

            return showError(
                    model,
                    "Password must contain at least 8 characters.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        // Validate age.
        int patientAge;

        try {
            patientAge = Integer.parseInt(age);
        } catch (NumberFormatException ex) {

            return showError(
                    model,
                    "Please enter a valid age.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        if (patientAge < 1 || patientAge > 120) {

            return showError(
                    model,
                    "Age must be between 1 and 120.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        // Validate gender selection.
        if (!List.of(
                "Female",
                "Male",
                "Other",
                "Prefer not to say"
        ).contains(gender)) {

            return showError(
                    model,
                    "Please select a valid gender.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        // Validate contact number.
        String phoneDigits = digitsOnly(contactNumber);

        if (phoneDigits.length() < 7
                || phoneDigits.length() > 15) {

            return showError(
                    model,
                    "Please enter a valid contact number.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        // Prevent duplicate login accounts.
        if (userRepository.existsByEmail(email)) {

            return showError(
                    model,
                    "This email is already registered. Please sign in.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        /*
         * IMPORTANT:
         * fullName was reassigned above, so make a final copy
         * before using it inside a lambda expression.
         */
        final String fullNameForLookup = fullName;

        // Find existing patient records with the same name.
        List<Patient> patientsWithSameName =
                patientRepository.findAll()
                        .stream()
                        .filter(p ->
                                p.getFullName() != null
                                && p.getFullName()
                                        .trim()
                                        .equalsIgnoreCase(
                                                fullNameForLookup))
                        .toList();

        // Reuse an existing record only when the contact number matches.
        Patient patient = patientsWithSameName.stream()
                .filter(p ->
                        digitsOnly(p.getContactNumber())
                                .equals(phoneDigits))
                .findFirst()
                .orElse(null);

        // Avoid linking an account to an unverified patient record.
        if (patient == null && !patientsWithSameName.isEmpty()) {

            return showError(
                    model,
                    "A patient with this name already exists, "
                    + "but the contact number does not match. "
                    + "Please contact the clinic to verify your record.",
                    fullName,
                    email,
                    age,
                    gender,
                    contactNumber,
                    medicalInformation);
        }

        // Create a new patient record when no matching record exists.
        if (patient == null) {

            patient = new Patient();
            patient.setFullName(fullName);
        }

        patient.setAge(patientAge);
        patient.setGender(gender);
        patient.setContactNumber(contactNumber);

        // Do not overwrite existing medical information.
        if (!medicalInformation.isBlank()
                && (patient.getMedicalInformation() == null
                || patient.getMedicalInformation().isBlank())) {

            patient.setMedicalInformation(medicalInformation);
        }

        // Save the patient record.
        patientRepository.save(patient);

        // Create the login account.
        User user = new User();

        user.setFullName(fullName);
        user.setEmail(email);

        // Never store the raw password.
        user.setPassword(passwordEncoder.encode(password));

        // Public registration can create PATIENT accounts only.
        user.setRole("PATIENT");

        userRepository.save(user);

        // Redirect to the login page after successful registration.
        return "redirect:/login?registered=true";
    }

    // Display an error and preserve non-password form values.
    private String showError(
            Model model,
            String error,
            String fullName,
            String email,
            String age,
            String gender,
            String contactNumber,
            String medicalInformation) {

        model.addAttribute("error", error);

        addFormValues(
                model,
                fullName,
                email,
                age,
                gender,
                contactNumber,
                medicalInformation);

        return "patient-register";
    }

    // Populate the registration form.
    private void addFormValues(
            Model model,
            String fullName,
            String email,
            String age,
            String gender,
            String contactNumber,
            String medicalInformation) {

        model.addAttribute("fullName", fullName);
        model.addAttribute("email", email);
        model.addAttribute("age", age);
        model.addAttribute("gender", gender);
        model.addAttribute("contactNumber", contactNumber);
        model.addAttribute(
                "medicalInformation",
                medicalInformation);
    }

    // Safely trim a possibly missing value.
    private String clean(String value) {

        return value == null ? "" : value.trim();
    }

    // Extract digits when validating a contact number.
    private String digitsOnly(String value) {

        return value == null
                ? ""
                : value.replaceAll("\\D", "");
    }
}
