package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.Student;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Student} profiles.
 *
 * @author @Sonsiunhan
 */
public interface StudentRepository extends JpaRepository<Student, Long> {

	Optional<Student> findByStudentCode(String studentCode);

	boolean existsByStudentCode(String studentCode);
}
