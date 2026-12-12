package com.healthsync.healthsync.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.healthsync.healthsync.entity.Appointment;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    // All appointments ordered by date and time.
    List<Appointment> findAllByOrderByAppointmentDateTimeAsc();

    // Appointments belonging to a particular patient.
    List<Appointment> findByPatient_IdOrderByAppointmentDateTimeAsc(
            Long patientId);

    // Count appointments having a particular status.
    long countByStatus(String status);

    // Count appointments that are not cancelled.
    long countByStatusNot(String status);

    // Retrieve one appointment belonging to a particular patient.
    @Query("""
        SELECT a
        FROM Appointment a
        WHERE a.id = :appointmentId
          AND a.patient.id = :patientId
        """)
    java.util.Optional<Appointment> findPatientAppointment(
            @Param("appointmentId") Long appointmentId,
            @Param("patientId") Long patientId);
}