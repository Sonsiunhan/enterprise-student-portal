package com.ooad.portal.persistence.repository.communication;

import com.ooad.portal.domain.communication.Comment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for ordered {@link Comment} messages.
 *
 * @author @Sonsiunhan
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

	Page<Comment> findByChannelIdOrderBySequenceNumberAsc(Long channelId, Pageable pageable);

	Optional<Comment> findTopByChannelIdOrderBySequenceNumberDesc(Long channelId);

	@EntityGraph(attributePaths = {"author", "author.role", "moderatedBy"})
	Page<Comment> findWithAuthorByChannelIdOrderBySequenceNumberAsc(Long channelId, Pageable pageable);

	@EntityGraph(attributePaths = {"author", "author.role", "moderatedBy"})
	List<Comment> findWithAuthorByChannelIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(Long channelId,
			long afterSequence);

	@EntityGraph(attributePaths = {"channel", "author", "author.role", "moderatedBy"})
	Optional<Comment> findWithDetailsById(Long id);
}
