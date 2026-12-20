package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.GroupInvitation;
import com.ooad.portal.domain.classandgroup.InvitationStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link GroupInvitation} records.
 *
 * @author @Sonsiunhan
 */
public interface GroupInvitationRepository extends JpaRepository<GroupInvitation, Long> {

	List<GroupInvitation> findByInvitedStudentUserIdAndStatus(Long studentId, InvitationStatus status);

	List<GroupInvitation> findByGroupId(Long groupId);
}
