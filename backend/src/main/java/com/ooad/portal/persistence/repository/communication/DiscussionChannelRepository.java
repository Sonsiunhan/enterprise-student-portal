package com.ooad.portal.persistence.repository.communication;

import com.ooad.portal.domain.communication.ChannelType;
import com.ooad.portal.domain.communication.DiscussionChannel;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link DiscussionChannel} records.
 *
 * @author @Sonsiunhan
 */
public interface DiscussionChannelRepository extends JpaRepository<DiscussionChannel, Long> {

	List<DiscussionChannel> findByChannelType(ChannelType channelType);

	List<DiscussionChannel> findByGroupId(Long groupId);

	Optional<DiscussionChannel> findByChannelTypeAndRequirementId(ChannelType channelType, Long requirementId);

	Optional<DiscussionChannel> findByChannelTypeAndAssignmentId(ChannelType channelType, Long assignmentId);

	Optional<DiscussionChannel> findByChannelTypeAndGroupId(ChannelType channelType, Long groupId);

	@EntityGraph(attributePaths = {"requirement", "requirement.enterprise", "assignment", "assignment.courseClass",
			"assignment.courseClass.lecturer", "assignment.courseClass.students", "assignment.reception",
			"assignment.reception.requirement", "assignment.reception.requirement.enterprise", "group",
			"group.assignment", "group.assignment.courseClass", "group.assignment.courseClass.lecturer",
			"group.assignment.reception", "group.assignment.reception.requirement",
			"group.assignment.reception.requirement.enterprise"})
	Optional<DiscussionChannel> findWithScopeDetailsById(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT c FROM DiscussionChannel c WHERE c.id = :id")
	Optional<DiscussionChannel> findByIdForUpdate(@Param("id") Long id);
}
