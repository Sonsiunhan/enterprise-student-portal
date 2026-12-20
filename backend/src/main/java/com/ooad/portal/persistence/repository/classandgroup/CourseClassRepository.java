package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.CourseClass;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link CourseClass} records.
 *
 * @author @Sonsiunhan
 */
public interface CourseClassRepository extends JpaRepository<CourseClass, Long> {

	Optional<CourseClass> findByClassCode(String classCode);

	List<CourseClass> findByLecturerUserId(Long lecturerId);

	List<CourseClass> findBySemester(String semester);

	@EntityGraph(attributePaths = {"lecturer", "students", "students.user"})
	Optional<CourseClass> findWithStudentsById(Long id);

	@EntityGraph(attributePaths = {"students"})
	List<CourseClass> findWithStudentsByLecturerUserIdOrderBySemesterDescClassCodeAsc(Long lecturerUserId);
}
