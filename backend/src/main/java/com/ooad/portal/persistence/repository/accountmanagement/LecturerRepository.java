package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.Lecturer;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Lecturer} profiles.
 *
 * @author @Sonsiunhan
 */
public interface LecturerRepository extends JpaRepository<Lecturer, Long> {

	Optional<Lecturer> findByLecturerCode(String lecturerCode);
}
