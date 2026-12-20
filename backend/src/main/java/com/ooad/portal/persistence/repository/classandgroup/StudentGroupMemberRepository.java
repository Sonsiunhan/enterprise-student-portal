package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.classandgroup.StudentGroupMemberId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link StudentGroupMember} links.
 *
 * @author @Sonsiunhan
 */
public interface StudentGroupMemberRepository extends JpaRepository<StudentGroupMember, StudentGroupMemberId> {

	List<StudentGroupMember> findByGroupId(Long groupId);

	boolean existsByGroupAssignmentIdAndStudentUserId(Long assignmentId, Long studentId);
}
