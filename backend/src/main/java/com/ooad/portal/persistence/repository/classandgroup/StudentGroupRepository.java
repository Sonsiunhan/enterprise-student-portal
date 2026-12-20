package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link StudentGroup} records.
 *
 * @author @Sonsiunhan
 */
public interface StudentGroupRepository extends JpaRepository<StudentGroup, Long> {

	List<StudentGroup> findByAssignmentId(Long assignmentId);

	boolean existsByAssignmentIdAndNameIgnoreCaseAndStatus(Long assignmentId, String name, GroupStatus status);

	@EntityGraph(attributePaths = {"assignment", "assignment.courseClass", "assignment.courseClass.students",
			"assignment.courseClass.students.user", "leader", "leader.user"})
	Optional<StudentGroup> findWithDetailsById(Long id);

	@EntityGraph(attributePaths = {"assignment", "assignment.courseClass", "assignment.courseClass.lecturer",
			"assignment.reception", "assignment.reception.requirement", "assignment.reception.requirement.enterprise",
			"leader", "leader.user"})
	Optional<StudentGroup> findWithWorkspaceDetailsById(Long id);

	@EntityGraph(attributePaths = {"leader", "leader.user"})
	List<StudentGroup> findByAssignmentIdOrderByNameAsc(Long assignmentId);
}
