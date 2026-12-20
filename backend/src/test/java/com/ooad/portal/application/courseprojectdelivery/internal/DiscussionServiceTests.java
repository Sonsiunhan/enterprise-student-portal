package com.ooad.portal.application.courseprojectdelivery.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.courseprojectdelivery.dto.request.ModerateCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.PostCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentResponse;
import com.ooad.portal.application.courseprojectdelivery.internal.discussion.DiscussionEventProducer;
import com.ooad.portal.application.courseprojectdelivery.internal.discussion.InMemoryDiscussionEventBroker;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.communication.ChannelType;
import com.ooad.portal.domain.communication.Comment;
import com.ooad.portal.domain.communication.DiscussionChannel;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.communication.CommentRepository;
import com.ooad.portal.persistence.repository.communication.DiscussionChannelRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests for {@link DiscussionService} covering 4-channel authorization,
 * Persist-before-Publish sequence numbering, reconnect replay, and soft-delete
 * moderation (SON-13, UC15).
 *
 * @author @Sonsiunhan
 */
class DiscussionServiceTests {

	private DiscussionChannelRepository channelRepository;
	private CommentRepository commentRepository;
	private RequirementRepository requirementRepository;
	private RequirementReceptionRepository receptionRepository;
	private AssignmentRepository assignmentRepository;
	private StudentGroupRepository studentGroupRepository;
	private StudentGroupMemberRepository memberRepository;
	private UserRepository userRepository;
	private InMemoryDiscussionEventBroker eventBroker;

	private DiscussionService service;

	private User lecturerUser;
	private User studentUser;
	private DiscussionChannel trilateralChannel;

	@BeforeEach
	void setUp() {
		channelRepository = mock(DiscussionChannelRepository.class);
		commentRepository = mock(CommentRepository.class);
		requirementRepository = mock(RequirementRepository.class);
		receptionRepository = mock(RequirementReceptionRepository.class);
		assignmentRepository = mock(AssignmentRepository.class);
		studentGroupRepository = mock(StudentGroupRepository.class);
		memberRepository = mock(StudentGroupMemberRepository.class);
		userRepository = mock(UserRepository.class);
		eventBroker = new InMemoryDiscussionEventBroker();

		service = new DiscussionService(channelRepository, commentRepository, requirementRepository,
				receptionRepository, assignmentRepository, studentGroupRepository, memberRepository, userRepository,
				new DiscussionEventProducer(eventBroker));

		Role lecturerRole = new Role("LECTURER", "Giảng viên", null);
		lecturerUser = new User("gv@portal.local", "hash", "GV A", null, AccountStatus.ACTIVE, lecturerRole);
		ReflectionTestUtils.setField(lecturerUser, "id", 10L);
		Lecturer lecturer = new Lecturer(lecturerUser, "GV01", "CNTT", "TS");
		ReflectionTestUtils.setField(lecturer, "userId", 10L);

		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		studentUser = new User("sv@portal.local", "hash", "SV 1", null, AccountStatus.ACTIVE, studentRole);
		ReflectionTestUtils.setField(studentUser, "id", 101L);
		Student student = new Student(studentUser, "SV001", "CNTT", "K67");
		ReflectionTestUtils.setField(student, "userId", 101L);

		Role entRole = new Role("ENTERPRISE", "Doanh nghiệp", null);
		User entUser = new User("ent@corp.vn", "hash", "DN ABC", null, AccountStatus.ACTIVE, entRole);
		ReflectionTestUtils.setField(entUser, "id", 30L);
		Enterprise enterprise = new Enterprise(entUser, "DN ABC", "0101010101", "Rep", null, null, null);
		ReflectionTestUtils.setField(enterprise, "userId", 30L);

		CourseClass cls = new CourseClass("IT3100-01", "IT3100", "OOAD", "20252", lecturer, "EXT-01");
		ReflectionTestUtils.setField(cls, "id", 20L);
		cls.enrollStudent(student);

		Requirement req = new Requirement(enterprise, "Req", "Desc", "Obj", "Java", "Web", RequirementStatus.PUBLISHED,
				Instant.now().plusSeconds(86400 * 10), Instant.now().plusSeconds(86400 * 60));
		ReflectionTestUtils.setField(req, "id", 40L);
		RequirementReception reception = new RequirementReception(req, lecturer, Instant.now(), null);
		ReflectionTestUtils.setField(reception, "id", 50L);
		Assignment assignment = new Assignment(cls, reception, "Bài tập", null, 1, 5, 3);
		ReflectionTestUtils.setField(assignment, "id", 60L);
		StudentGroup group = new StudentGroup(assignment, "Nhóm 1", student);
		ReflectionTestUtils.setField(group, "id", 70L);

		trilateralChannel = new DiscussionChannel(ChannelType.PROJECT_TRILATERAL, null, null, group, "3 bên");
		ReflectionTestUtils.setField(trilateralChannel, "id", 80L);
	}

	@Test
	void postCommentIncrementsSequenceAndPublishesEvent() {
		when(channelRepository.findWithScopeDetailsById(80L)).thenReturn(Optional.of(trilateralChannel));
		when(memberRepository.existsByGroupIdAndStudentUserId(70L, 101L)).thenReturn(true);
		when(channelRepository.findByIdForUpdate(80L)).thenReturn(Optional.of(trilateralChannel));
		when(userRepository.findWithRoleById(101L)).thenReturn(Optional.of(studentUser));
		when(commentRepository.findTopByChannelIdOrderBySequenceNumberDesc(80L))
				.thenReturn(Optional.of(new Comment(trilateralChannel, lecturerUser, "Prev", 4L)));
		when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
			Comment c = inv.getArgument(0);
			ReflectionTestUtils.setField(c, "id", 900L);
			return c;
		});

		DiscussionCommentResponse res = service.postComment(101L, "STUDENT", 80L,
				new PostCommentRequest("Xin hỏi về API"));

		assertThat(res.id()).isEqualTo(900L);
		assertThat(res.sequenceNumber()).isEqualTo(5L);
		assertThat(res.content()).isEqualTo("Xin hỏi về API");

		assertThat(eventBroker.getPublishedEvents()).hasSize(1);
		assertThat(eventBroker.getPublishedEvents().get(0).eventType())
				.isEqualTo(DiscussionCommentEvent.EVENT_COMMENT_CREATED);
		assertThat(eventBroker.getPublishedEvents().get(0).channelId()).isEqualTo(80L);
	}

	@Test
	void moderateCommentSoftDeletesMasksContentAndPublishesModerationEvent() {
		Comment comment = new Comment(trilateralChannel, studentUser, "Nội dung vi phạm", 2L);
		ReflectionTestUtils.setField(comment, "id", 901L);

		when(commentRepository.findWithDetailsById(901L)).thenReturn(Optional.of(comment));
		when(channelRepository.findWithScopeDetailsById(80L)).thenReturn(Optional.of(trilateralChannel));
		when(userRepository.findById(10L)).thenReturn(Optional.of(lecturerUser));
		when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));

		DiscussionCommentResponse res = service.moderateComment(10L, "LECTURER", 901L,
				new ModerateCommentRequest("Ngôn từ không phù hợp"));

		assertThat(res.deleted()).isTrue();
		assertThat(res.content()).isEqualTo(DiscussionCommentResponse.MODERATED_CONTENT_PLACEHOLDER);
		assertThat(res.moderationReason()).isEqualTo("Ngôn từ không phù hợp");

		assertThat(eventBroker.getPublishedEvents()).hasSize(1);
		assertThat(eventBroker.getPublishedEvents().get(0).eventType())
				.isEqualTo(DiscussionCommentEvent.EVENT_COMMENT_MODERATED);
	}

	@Test
	void moderateCommentRejectsUnauthorizedLecturer() {
		Comment comment = new Comment(trilateralChannel, studentUser, "Nội dung", 2L);
		ReflectionTestUtils.setField(comment, "id", 902L);
		when(commentRepository.findWithDetailsById(902L)).thenReturn(Optional.of(comment));
		when(channelRepository.findWithScopeDetailsById(80L)).thenReturn(Optional.of(trilateralChannel));

		assertThatThrownBy(() -> service.moderateComment(999L, "LECTURER", 902L, new ModerateCommentRequest("Spam")))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.FORBIDDEN);
	}

	@Test
	void getChannelCommentsSupportsAfterSequenceReplay() {
		Comment c2 = new Comment(trilateralChannel, studentUser, "Msg 2", 2L);
		ReflectionTestUtils.setField(c2, "id", 910L);
		when(channelRepository.findWithScopeDetailsById(80L)).thenReturn(Optional.of(trilateralChannel));
		when(memberRepository.existsByGroupIdAndStudentUserId(70L, 101L)).thenReturn(true);
		when(commentRepository.findWithAuthorByChannelIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(80L, 1L))
				.thenReturn(List.of(c2));

		PageResponse<DiscussionCommentResponse> page = service.getChannelComments(101L, "STUDENT", 80L, 1L,
				PageRequest.of(0, 50));

		assertThat(page.items()).hasSize(1);
		assertThat(page.items().get(0).sequenceNumber()).isEqualTo(2L);
	}
}
