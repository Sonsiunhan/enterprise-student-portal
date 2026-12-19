package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.Assignment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Assignment} records.
 *
 * @author @Sonsiunhan
 */
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

	List<Assignment> findByCourseClassId(Long courseClassId);

	boolean existsByReceptionId(Long receptionId);
}
