package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.StudentGroup;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link StudentGroup} records.
 *
 * @author @Sonsiunhan
 */
public interface StudentGroupRepository extends JpaRepository<StudentGroup, Long> {

	List<StudentGroup> findByAssignmentId(Long assignmentId);
}
