package com.ooad.portal.common.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

/**
 * Unit tests for {@link ApiResponse} and {@link PageResponse}.
 *
 * @author @Sonsiunhan
 */
class ApiResponseTests {

	@Test
	void okFactoryReturnsSuccessEnvelope() {
		ApiResponse<String> response = ApiResponse.ok("payload");

		assertThat(response.success()).isTrue();
		assertThat(response.code()).isEqualTo("OK");
		assertThat(response.message()).isEqualTo("Thành công");
		assertThat(response.data()).isEqualTo("payload");
		assertThat(response.errors()).isNull();
		assertThat(response.timestamp()).isNotNull();
	}

	@Test
	void okWithCustomMessageReturnsCustomMessage() {
		ApiResponse<Integer> response = ApiResponse.ok("Đã tạo thành công", 42);

		assertThat(response.success()).isTrue();
		assertThat(response.message()).isEqualTo("Đã tạo thành công");
		assertThat(response.data()).isEqualTo(42);
	}

	@Test
	void errorFactoryReturnsFailureEnvelopeWithoutData() {
		ApiResponse<Void> response = ApiResponse.error("NOT_FOUND", "Không tìm thấy");

		assertThat(response.success()).isFalse();
		assertThat(response.code()).isEqualTo("NOT_FOUND");
		assertThat(response.message()).isEqualTo("Không tìm thấy");
		assertThat(response.data()).isNull();
		assertThat(response.errors()).isNull();
		assertThat(response.timestamp()).isNotNull();
	}

	@Test
	void validationErrorDefensivelyCopiesErrorsList() {
		List<FieldErrorDetail> mutableErrors = new ArrayList<>();
		mutableErrors.add(new FieldErrorDetail("email", "Email không hợp lệ"));

		ApiResponse<Void> response = ApiResponse.validationError("VALIDATION_ERROR", "Dữ liệu chưa hợp lệ",
				mutableErrors);
		mutableErrors.add(new FieldErrorDetail("password", "Quá ngắn"));

		assertThat(response.success()).isFalse();
		assertThat(response.errors()).hasSize(1);
		assertThat(response.errors().getFirst().field()).isEqualTo("email");
		assertThatThrownBy(() -> response.errors().add(new FieldErrorDetail("x", "y")))
				.isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void pageResponseFromMapsSpringPageAndDefensivelyCopiesItems() {
		List<String> mutableItems = new ArrayList<>(List.of("item-1", "item-2"));
		Page<String> springPage = new PageImpl<>(mutableItems, PageRequest.of(0, 2), 5);

		PageResponse<String> pageResponse = PageResponse.from(springPage);
		mutableItems.add("item-3");

		assertThat(pageResponse.items()).containsExactly("item-1", "item-2");
		assertThat(pageResponse.page()).isZero();
		assertThat(pageResponse.size()).isEqualTo(2);
		assertThat(pageResponse.totalElements()).isEqualTo(5);
		assertThat(pageResponse.totalPages()).isEqualTo(3);
		assertThat(pageResponse.hasNext()).isTrue();
		assertThatThrownBy(() -> pageResponse.items().add("item-4")).isInstanceOf(UnsupportedOperationException.class);
	}
}
