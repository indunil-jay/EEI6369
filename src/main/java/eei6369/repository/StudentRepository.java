package eei6369.repository;

import eei6369.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByRegistrationNumber(String registrationNumber);

    boolean existsByEmail(String email);

    boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);
}
