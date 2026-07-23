package app.repo;

import app.model.Appointment;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository {
    String save(Appointment appointment);
    void update(Appointment appointment);
    void delete(String id);
    Optional<Appointment> findById(String id);
    List<Appointment> findAll();
    List<Appointment> findInRange(LocalDateTime start, LocalDateTime end);
}