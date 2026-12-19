package com.ooad.portal.domain.communication;

import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/**
 * Persisted discussion comment with per-channel server sequence number for
 * Persist-before-Publish replay and soft-delete moderation support (UC15,
 * P1-12).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "comments", uniqueConstraints = @UniqueConstraint(name = "uq_comment_channel_sequence", columnNames = {
		"channel_id", "sequence_number"}))
public class Comment extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "channel_id", nullable = false)
	private DiscussionChannel channel;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "author_id", nullable = false)
	private User author;

	@Column(name = "content", nullable = false, columnDefinition = "TEXT")
	private String content;

	@Column(name = "sequence_number", nullable = false)
	private long sequenceNumber;

	@Column(name = "deleted", nullable = false)
	private boolean deleted;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "moderated_by_id")
	private User moderatedBy;

	@Column(name = "moderated_at")
	private Instant moderatedAt;

	@Column(name = "moderation_reason", columnDefinition = "TEXT")
	private String moderationReason;

	protected Comment() {
	}

	public Comment(DiscussionChannel channel, User author, String content, long sequenceNumber) {
		this.channel = channel;
		this.author = author;
		this.content = content;
		this.sequenceNumber = sequenceNumber;
		this.deleted = false;
	}

	public Long getId() {
		return id;
	}

	public DiscussionChannel getChannel() {
		return channel;
	}

	public User getAuthor() {
		return author;
	}

	public String getContent() {
		return content;
	}

	public long getSequenceNumber() {
		return sequenceNumber;
	}

	public boolean isDeleted() {
		return deleted;
	}

	public User getModeratedBy() {
		return moderatedBy;
	}

	public Instant getModeratedAt() {
		return moderatedAt;
	}

	public String getModerationReason() {
		return moderationReason;
	}

	/**
	 * Soft-deletes a comment during moderation while preserving audit history.
	 *
	 * @author @Sonsiunhan
	 */
	public void moderate(User moderator, String reason, Instant moderatedAt) {
		this.deleted = true;
		this.moderatedBy = moderator;
		this.moderationReason = reason;
		this.moderatedAt = moderatedAt;
	}
}
