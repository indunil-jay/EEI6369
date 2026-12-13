package eei6369.service;

import eei6369.dto.StudentRequest;
import eei6369.dto.StudentResponse;
import eei6369.exception.ResourceNotFoundException;
import eei6369.exception.StudentAlreadyRegisteredException;
import eei6369.model.Student;
import eei6369.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional
    public StudentResponse register(StudentRequest request) {
        if (studentRepository.existsByRegistrationNumber(request.registrationNumber())) {
            throw registrationNumberTaken(request.registrationNumber());
        }
        if (studentRepository.existsByEmail(request.email())) {
            throw emailTaken(request.email());
        }
        Student student = new Student(
                request.registrationNumber(),
                request.fullName(),
                request.email(),
                request.programme()
        );
        return toResponse(studentRepository.save(student));
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> listStudents() {
        return studentRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentResponse findStudent(Long id) {
        return toResponse(requireStudent(id));
    }

    @Transactional
    public StudentResponse amendDetails(Long id, StudentRequest request) {
        Student student = requireStudent(id);
        if (studentRepository.existsByRegistrationNumberAndIdNot(request.registrationNumber(), id)) {
            throw registrationNumberTaken(request.registrationNumber());
        }
        if (studentRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw emailTaken(request.email());
        }
        student.updateDetails(
                request.registrationNumber(),
                request.fullName(),
                request.email(),
                request.programme()
        );
        // Flush so the response carries the new updatedAt value
        return toResponse(studentRepository.saveAndFlush(student));
    }

    @Transactional
    public void withdraw(Long id) {
        studentRepository.delete(requireStudent(id));
    }

    private Student requireStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
    }

    private StudentAlreadyRegisteredException registrationNumberTaken(String registrationNumber) {
        return new StudentAlreadyRegisteredException(
                "A student with registration number '" + registrationNumber + "' already exists");
    }

    private StudentAlreadyRegisteredException emailTaken(String email) {
        return new StudentAlreadyRegisteredException("A student with email '" + email + "' already exists");
    }

    private StudentResponse toResponse(Student student) {
        return new StudentResponse(
                student.getId(),
                student.getRegistrationNumber(),
                student.getFullName(),
                student.getEmail(),
                student.getProgramme(),
                student.getCreatedAt(),
                student.getUpdatedAt()
        );
    }
}
