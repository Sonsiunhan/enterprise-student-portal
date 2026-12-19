package com.ooad.portal.persistence.repository.communication;

import com.ooad.portal.domain.communication.ChannelType;
import com.ooad.portal.domain.communication.DiscussionChannel;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link DiscussionChannel} records.
 *
 * @author @Sonsiunhan
 */
public interface DiscussionChannelRepository extends JpaRepository<DiscussionChannel, Long> {

	List<DiscussionChannel> findByChannelType(ChannelType channelType);

	List<DiscussionChannel> findByGroupId(Long groupId);
}
