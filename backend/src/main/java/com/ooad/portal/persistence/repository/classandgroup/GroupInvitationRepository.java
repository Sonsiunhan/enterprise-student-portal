package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.GroupInvitation;
import com.ooad.portal.domain.classandgroup.InvitationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link GroupInvitation} records.
 *
 * @author @Sonsiunhan
 */
public interface GroupInvitationRepository extends JpaRepository<GroupInvitation, Long> {

	List<GroupInvitation> findByInvitedStudentUserIdAndStatus(Long studentId, InvitationStatus status);

	List<GroupInvitation> findByGroupId(Long groupId);

	List<GroupInvitation> findByGroupIdAndStatus(Long groupId, InvitationStatus status);

	List<GroupInvitation> findByGroupAssignmentIdAndInvitedStudentUserIdAndStatus(Long assignmentId, Long studentId,
			InvitationStatus status);

	boolean existsByGroupIdAndInvitedStudentUserIdAndStatusAndExpiresAtAfter(Long groupId, Long studentId,
			InvitationStatus status, Instant now);

	@EntityGraph(attributePaths = {"group", "group.assignment", "group.assignment.courseClass",
			"group.assignment.courseClass.students", "group.leader", "group.leader.user", "invitedStudent",
			"invitedStudent.user", "invitedBy", "invitedBy.user"})
	Optional<GroupInvitation> findWithDetailsById(Long id);

	@EntityGraph(attributePaths = {"group", "group.assignment", "group.assignment.courseClass", "invitedStudent",
			"invitedStudent.user", "invitedBy", "invitedBy.user"})
	List<GroupInvitation> findWithDetailsByInvitedStudentUserIdAndStatusOrderByCreatedAtDesc(Long studentId,
			InvitationStatus status);

	@EntityGraph(attributePaths = {"group", "group.assignment", "group.assignment.courseClass", "invitedStudent",
			"invitedStudent.user", "invitedBy", "invitedBy.user"})
	List<GroupInvitation> findWithDetailsByGroupIdAndStatusOrderByCreatedAtDesc(Long groupId, InvitationStatus status);
}
