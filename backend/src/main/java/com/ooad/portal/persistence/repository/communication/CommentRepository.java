package com.ooad.portal.persistence.repository.communication;

import com.ooad.portal.domain.communication.Comment;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for ordered {@link Comment} messages.
 *
 * @author @Sonsiunhan
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

	Page<Comment> findByChannelIdOrderBySequenceNumberAsc(Long channelId, Pageable pageable);

	Optional<Comment> findTopByChannelIdOrderBySequenceNumberDesc(Long channelId);
}
