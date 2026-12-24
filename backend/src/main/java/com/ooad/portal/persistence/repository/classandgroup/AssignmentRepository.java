package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link Assignment} records.
 *
 * @author @Sonsiunhan
 */
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

	List<Assignment> findByCourseClassId(Long courseClassId);

	boolean existsByReceptionId(Long receptionId);

	boolean existsByCourseClassIdAndReceptionIdAndStatus(Long courseClassId, Long receptionId, AssignmentStatus status);

	long countByCourseClassIdAndStatus(Long courseClassId, AssignmentStatus status);

	@EntityGraph(attributePaths = {"courseClass", "courseClass.lecturer", "courseClass.students",
			"courseClass.students.user", "reception", "reception.requirement", "reception.requirement.enterprise"})
	Optional<Assignment> findWithDetailsById(Long id);

	@EntityGraph(attributePaths = {"courseClass", "reception", "reception.requirement",
			"reception.requirement.enterprise"})
	@Query("""
			SELECT a FROM Assignment a
			WHERE a.courseClass.lecturer.userId = :lecturerUserId
			  AND (:courseClassId IS NULL OR a.courseClass.id = :courseClassId)
			  AND (:status IS NULL OR a.status = :status)
			ORDER BY a.createdAt DESC, a.id DESC
			""")
	List<Assignment> findByLecturerAndFilters(@Param("lecturerUserId") Long lecturerUserId,
			@Param("courseClassId") Long courseClassId, @Param("status") AssignmentStatus status);

	@EntityGraph(attributePaths = {"courseClass", "reception", "reception.requirement",
			"reception.requirement.enterprise"})
	@Query("""
			SELECT DISTINCT a FROM Assignment a
			JOIN a.courseClass.students s
			WHERE s.userId = :studentUserId
			  AND a.status <> com.ooad.portal.domain.classandgroup.AssignmentStatus.CANCELLED
			ORDER BY a.createdAt DESC, a.id DESC
			""")
	List<Assignment> findByEnrolledStudent(@Param("studentUserId") Long studentUserId);

	@EntityGraph(attributePaths = {"courseClass", "reception", "reception.requirement",
			"reception.requirement.enterprise"})
	@Query("""
			SELECT a FROM Assignment a
			WHERE a.reception.requirement.enterprise.userId = :enterpriseUserId
			  AND a.status <> com.ooad.portal.domain.classandgroup.AssignmentStatus.CANCELLED
			ORDER BY a.createdAt DESC, a.id DESC
			""")
	List<Assignment> findByEnterprise(@Param("enterpriseUserId") Long enterpriseUserId);
}
