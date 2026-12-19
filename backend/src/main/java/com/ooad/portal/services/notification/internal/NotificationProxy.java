package com.ooad.portal.services.notification.internal;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationRecord;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Primary service proxy implementing {@link INotificationService}: persists
 * notification records first ({@code Persist-before-Publish}) and delegates
 * asynchronous Kafka dispatch to {@link NotificationProducer}.
 *
 * @author @Sonsiunhan
 */
@Service
public class NotificationProxy implements INotificationService {

	private final NotificationRecordRepository notificationRecordRepository;
	private final NotificationProducer notificationProducer;

	public NotificationProxy(NotificationRecordRepository notificationRecordRepository,
			NotificationProducer notificationProducer) {
		this.notificationRecordRepository = notificationRecordRepository;
		this.notificationProducer = notificationProducer;
	}

	@Override
	@Transactional
	public NotificationRecord send(NotificationCommand command) {
		validateCommand(command);

		NotificationRecord record = new NotificationRecord(UUID.randomUUID().toString(), command.recipientUserId(),
				command.recipientEmail(), command.eventType(), command.channel(), command.title().trim(),
				command.content().trim(), command.referenceType(), command.referenceId());
		NotificationRecord saved = notificationRecordRepository.save(record);
		notificationProducer.publishAfterCommit(saved.toEvent());
		return saved;
	}

	@Override
	@Transactional
	public List<NotificationRecord> sendBatch(List<NotificationCommand> commands) {
		if (commands == null || commands.isEmpty()) {
			return List.of();
		}
		List<NotificationRecord> results = new ArrayList<>(commands.size());
		for (NotificationCommand command : commands) {
			results.add(send(command));
		}
		return List.copyOf(results);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<NotificationRecord> getUserNotifications(Long recipientUserId, Pageable pageable) {
		return notificationRecordRepository.findByRecipientUserIdOrderByCreatedAtDesc(recipientUserId, pageable);
	}

	@Override
	@Transactional(readOnly = true)
	public long countUnread(Long recipientUserId) {
		return notificationRecordRepository.countByRecipientUserIdAndReadFalse(recipientUserId);
	}

	@Override
	@Transactional
	public NotificationRecord markAsRead(Long notificationId, Long requesterUserId) {
		NotificationRecord record = notificationRecordRepository.findById(notificationId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy thông báo"));
		if (!record.getRecipientUserId().equals(requesterUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền thao tác trên thông báo này");
		}
		record.markAsRead(Instant.now());
		return notificationRecordRepository.save(record);
	}

	@Override
	@Transactional
	public int markAllAsRead(Long requesterUserId) {
		return notificationRecordRepository.markAllAsReadByRecipientUserId(requesterUserId, Instant.now());
	}

	private void validateCommand(NotificationCommand command) {
		if (command == null || command.recipientUserId() == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Thiếu thông tin người nhận thông báo");
		}
		if (command.eventType() == null || command.channel() == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Thiếu loại sự kiện hoặc kênh gửi thông báo");
		}
		if (command.title() == null || command.title().isBlank() || command.content() == null
				|| command.content().isBlank()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Tiêu đề và nội dung thông báo không được để trống");
		}
	}
}
