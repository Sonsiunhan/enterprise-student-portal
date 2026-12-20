package com.ooad.portal.application.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import com.ooad.portal.services.notification.internal.NotificationConsumer;
import com.ooad.portal.services.notification.internal.broker.InMemoryNotificationEventBroker;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end MockMvc integration tests covering asynchronous notification
 * dispatch, consumer delivery, JWT protection, and owner-only read endpoints.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private INotificationService notificationService;

	@Autowired
	private NotificationConsumer notificationConsumer;

	@Autowired
	private InMemoryNotificationEventBroker inMemoryBroker;

	@Autowired
	private NotificationRecordRepository notificationRecordRepository;

	@Autowired
	private UserRepository userRepository;

	@BeforeEach
	void cleanUp() {
		notificationRecordRepository.deleteAll();
		inMemoryBroker.clear();
	}

	@Test
	void anonymousRequestToNotificationsIsRejectedWith401() throws Exception {
		mockMvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/v1/notifications/unread-count")).andExpect(status().isUnauthorized());
	}

	@Test
	void endToEndSendConsumeListMarkReadAndPreventCrossUserAccess() throws Exception {
		User admin = userRepository.findByEmailIgnoreCase("admin@portal.local").orElseThrow();
		String adminToken = loginAndGetAccessToken("admin@portal.local", "Portal@123");
		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");

		NotificationRecord first = notificationService.send(new NotificationCommand(admin.getId(), admin.getEmail(),
				NotificationEventType.ENTERPRISE_REGISTERED, NotificationChannel.BOTH, "Hồ sơ doanh nghiệp mới",
				"Doanh nghiệp XYZ vừa nộp minh chứng pháp lý.", "ENTERPRISE", 200L));
		NotificationRecord second = notificationService.send(new NotificationCommand(admin.getId(), admin.getEmail(),
				NotificationEventType.REQUIREMENT_SUBMITTED, NotificationChannel.IN_APP, "Yêu cầu thực tế mới",
				"Có yêu cầu mới chờ duyệt.", "REQUIREMENT", 201L));

		assertThat(inMemoryBroker.getPublishedEvents()).hasSize(2);

		// Simulate Kafka consumer processing both committed events
		for (NotificationEvent event : inMemoryBroker.getPublishedEvents()) {
			notificationConsumer.handleEvent(event);
		}

		assertThat(notificationRecordRepository.findById(first.getId()).orElseThrow().getStatus())
				.isEqualTo(NotificationStatus.SENT);
		assertThat(notificationRecordRepository.findById(second.getId()).orElseThrow().getStatus())
				.isEqualTo(NotificationStatus.SENT);

		// Admin lists own notifications & unread count = 2
		mockMvc.perform(get("/api/v1/notifications").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.totalElements").value(2));

		mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.unreadCount").value(2));

		// Another user (student) cannot mark admin's notification as read -> 403
		mockMvc.perform(patch("/api/v1/notifications/" + first.getId() + "/read").header("Authorization",
				"Bearer " + studentToken)).andExpect(status().isForbidden());

		// Admin marks first notification as read -> unread count becomes 1
		mockMvc.perform(patch("/api/v1/notifications/" + first.getId() + "/read").header("Authorization",
				"Bearer " + adminToken)).andExpect(status().isOk()).andExpect(jsonPath("$.data.read").value(true));

		mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.unreadCount").value(1));

		// Admin marks all remaining notifications as read -> unread count becomes 0
		mockMvc.perform(patch("/api/v1/notifications/read-all").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.updatedCount").value(1));

		mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.unreadCount").value(0));
	}

	private String loginAndGetAccessToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult result = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
		return root.path("data").path("accessToken").asText();
	}
}
