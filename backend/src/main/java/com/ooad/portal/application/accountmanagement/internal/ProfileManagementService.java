package com.ooad.portal.application.accountmanagement.internal;

import com.ooad.portal.application.accountmanagement.IProfileManagement;
import com.ooad.portal.application.accountmanagement.dto.request.UpdateProfileRequest;
import com.ooad.portal.application.accountmanagement.dto.response.UserProfileResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Administrator;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.AdministratorRepository;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling self-service profile retrieval and
 * role-scoped profile updates (UC03). External callers MUST go through
 * {@link IProfileManagement}.
 *
 * @author Hieu
 */
@Service
class ProfileManagementService {

	private static final String ADMIN_ROLE_CODE = "ADMIN";
	private static final String ENTERPRISE_ROLE_CODE = "ENTERPRISE";
	private static final String LECTURER_ROLE_CODE = "LECTURER";
	private static final String STUDENT_ROLE_CODE = "STUDENT";

	private final UserRepository userRepository;
	private final StudentRepository studentRepository;
	private final LecturerRepository lecturerRepository;
	private final EnterpriseRepository enterpriseRepository;
	private final AdministratorRepository administratorRepository;

	ProfileManagementService(UserRepository userRepository, StudentRepository studentRepository,
			LecturerRepository lecturerRepository, EnterpriseRepository enterpriseRepository,
			AdministratorRepository administratorRepository) {
		this.userRepository = userRepository;
		this.studentRepository = studentRepository;
		this.lecturerRepository = lecturerRepository;
		this.enterpriseRepository = enterpriseRepository;
		this.administratorRepository = administratorRepository;
	}

	@Transactional(readOnly = true)
	UserProfileResponse getProfile(Long userId) {
		User user = loadUser(userId);
		String roleCode = user.getRole().getCode();
		return buildProfileResponse(user, roleCode);
	}

	/**
	 * Updates personal contact fields and role-permitted profile details while
	 * keeping academic Training System fields immutable for students and lecturers
	 * (UC03, [2] §3.3.4).
	 *
	 * @author Hieu
	 */
	@Transactional
	UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
		User user = loadUser(userId);
		String roleCode = user.getRole().getCode();

		user.updateProfile(request.fullName().trim(), trimToNull(request.phone()));
		User savedUser = userRepository.save(user);

		if (ENTERPRISE_ROLE_CODE.equals(roleCode)) {
			Enterprise enterprise = enterpriseRepository.findById(userId)
					.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy hồ sơ doanh nghiệp"));
			String companyName = resolveRequiredField(request.companyName(), enterprise.getCompanyName(),
					"Tên doanh nghiệp không được để trống");
			String representativeName = resolveRequiredField(request.representativeName(),
					enterprise.getRepresentativeName(), "Tên người đại diện không được để trống");
			String website = request.website() != null ? trimToNull(request.website()) : enterprise.getWebsite();
			String description = request.description() != null
					? trimToNull(request.description())
					: enterprise.getDescription();

			enterprise.updateCompanyProfile(companyName, representativeName, website, description);
			Enterprise savedEnterprise = enterpriseRepository.save(enterprise);
			return UserProfileResponse.from(savedUser, roleCode, null, null, savedEnterprise, null);
		}

		if (ADMIN_ROLE_CODE.equals(roleCode)) {
			Administrator administrator = administratorRepository.findById(userId).orElse(null);
			if (administrator != null && request.department() != null) {
				administrator.updateDepartment(trimToNull(request.department()));
				administrator = administratorRepository.save(administrator);
			}
			return UserProfileResponse.from(savedUser, roleCode, null, null, null, administrator);
		}

		return buildProfileResponse(savedUser, roleCode);
	}

	private User loadUser(Long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản người dùng"));
	}

	private UserProfileResponse buildProfileResponse(User user, String roleCode) {
		Long userId = user.getId();
		Student student = STUDENT_ROLE_CODE.equals(roleCode) ? studentRepository.findById(userId).orElse(null) : null;
		Lecturer lecturer = LECTURER_ROLE_CODE.equals(roleCode)
				? lecturerRepository.findById(userId).orElse(null)
				: null;
		Enterprise enterprise = ENTERPRISE_ROLE_CODE.equals(roleCode)
				? enterpriseRepository.findById(userId).orElse(null)
				: null;
		Administrator administrator = ADMIN_ROLE_CODE.equals(roleCode)
				? administratorRepository.findById(userId).orElse(null)
				: null;
		return UserProfileResponse.from(user, roleCode, student, lecturer, enterprise, administrator);
	}

	private String resolveRequiredField(String incomingValue, String currentValue, String blankMessage) {
		if (incomingValue == null) {
			return currentValue;
		}
		String trimmed = incomingValue.trim();
		if (trimmed.isEmpty()) {
			throw new BusinessException(ErrorCode.VALIDATION_ERROR, blankMessage);
		}
		return trimmed;
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
