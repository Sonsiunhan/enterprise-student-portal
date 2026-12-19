package com.ooad.portal.domain.communication;

import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Real-time discussion channel scoped to a requirement, assignment, or student
 * group (UC15).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "discussion_channels")
public class DiscussionChannel extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(name = "channel_type", nullable = false, length = 40)
	private ChannelType channelType;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "requirement_id")
	private Requirement requirement;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assignment_id")
	private Assignment assignment;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "group_id")
	private StudentGroup group;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	protected DiscussionChannel() {
	}

	public DiscussionChannel(ChannelType channelType, Requirement requirement, Assignment assignment,
			StudentGroup group, String title) {
		this.channelType = channelType;
		this.requirement = requirement;
		this.assignment = assignment;
		this.group = group;
		this.title = title;
	}

	public Long getId() {
		return id;
	}

	public ChannelType getChannelType() {
		return channelType;
	}

	public Requirement getRequirement() {
		return requirement;
	}

	public Assignment getAssignment() {
		return assignment;
	}

	public StudentGroup getGroup() {
		return group;
	}

	public String getTitle() {
		return title;
	}
}
