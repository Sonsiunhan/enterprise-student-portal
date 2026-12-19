package com.ooad.portal.common.exception;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ooad.portal.common.security.JwtAuthenticationFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Web slice tests verifying {@link GlobalExceptionHandler} across business,
 * validation, malformed JSON, and unexpected server error scenarios.
 *
 * @author @Sonsiunhan
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTests.DummyExceptionController.class, excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class))
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, GlobalExceptionHandlerTests.DummyExceptionController.class})
class GlobalExceptionHandlerTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void businessExceptionReturnsMappedStatusAndMessage() throws Exception {
		mockMvc.perform(get("/test-errors/not-found")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false)).andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.message").value("Không tìm thấy yêu cầu #99"));
	}

	@Test
	void validationFailureReturnsBadRequestWithFieldDetails() throws Exception {
		String invalidPayload = """
				{
				  "title": "",
				  "maxMembers": 0
				}
				""";

		mockMvc.perform(post("/test-errors/validate").contentType(MediaType.APPLICATION_JSON).content(invalidPayload))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("title", "maxMembers")))
				.andExpect(jsonPath("$.errors[*].message",
						containsInAnyOrder("Tiêu đề không được để trống", "Số thành viên phải lớn hơn 0")));
	}

	@Test
	void malformedJsonReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/test-errors/validate").contentType(MediaType.APPLICATION_JSON).content("{invalid-json"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
	}

	@Test
	void unexpectedExceptionReturnsInternalErrorWithoutLeakingDetails() throws Exception {
		mockMvc.perform(get("/test-errors/unexpected")).andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.success").value(false)).andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.message").value(ErrorCode.INTERNAL_ERROR.getDefaultMessage()))
				.andExpect(content().string(not(containsString("secret db error"))));
	}

	record DummyRequest(@NotBlank(message = "Tiêu đề không được để trống") String title,
			@Min(value = 1, message = "Số thành viên phải lớn hơn 0") int maxMembers) {
	}

	@RestController
	@RequestMapping("/test-errors")
	static class DummyExceptionController {

		@GetMapping("/not-found")
		void triggerNotFound() {
			throw new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu #99");
		}

		@PostMapping("/validate")
		String triggerValidation(@Valid @RequestBody DummyRequest request) {
			return request.title();
		}

		@GetMapping("/unexpected")
		void triggerUnexpected() {
			throw new RuntimeException("secret db error");
		}
	}
}
