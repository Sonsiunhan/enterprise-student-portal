package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.classandgroup.StudentGroupMemberId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link StudentGroupMember} links.
 *
 * @author @Sonsiunhan
 */
public interface StudentGroupMemberRepository extends JpaRepository<StudentGroupMember, StudentGroupMemberId> {

	List<StudentGroupMember> findByGroupId(Long groupId);

	boolean existsByGroupAssignmentIdAndStudentUserId(Long assignmentId, Long studentId);

	boolean existsByGroupAssignmentIdAndGroupStatusAndStudentUserId(Long assignmentId, GroupStatus status,
			Long studentId);

	boolean existsByGroupIdAndStudentUserId(Long groupId, Long studentId);

	long countByGroupId(Long groupId);

	void deleteByGroupIdAndStudentUserId(Long groupId, Long studentId);

	void deleteByGroupId(Long groupId);

	@EntityGraph(attributePaths = {"student", "student.user"})
	List<StudentGroupMember> findWithStudentByGroupIdOrderByJoinedAtAsc(Long groupId);

	@EntityGraph(attributePaths = {"group", "group.assignment", "group.assignment.courseClass", "group.leader",
			"group.leader.user"})
	List<StudentGroupMember> findByStudentUserIdAndGroupStatusOrderByJoinedAtDesc(Long studentId, GroupStatus status);

	@EntityGraph(attributePaths = {"group", "group.assignment", "group.assignment.courseClass", "group.leader",
			"group.leader.user"})
	Optional<StudentGroupMember> findByGroupAssignmentIdAndGroupStatusAndStudentUserId(Long assignmentId,
			GroupStatus status, Long studentId);
}
