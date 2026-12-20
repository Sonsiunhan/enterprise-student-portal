package com.ooad.portal.domain.classandgroup;

import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Academic course class synchronized from the external TrainingSystem (UC19)
 * and used by lecturers to assign project tasks (UC13).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "course_classes")
public class CourseClass extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "class_code", nullable = false, unique = true, length = 50)
	private String classCode;

	@Column(name = "course_code", nullable = false, length = 50)
	private String courseCode;

	@Column(name = "course_name", nullable = false, length = 255)
	private String courseName;

	@Column(name = "semester", nullable = false, length = 30)
	private String semester;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "lecturer_id", nullable = false)
	private Lecturer lecturer;

	@Column(name = "external_id", length = 100)
	private String externalId;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "course_class_students", joinColumns = @JoinColumn(name = "course_class_id"), inverseJoinColumns = @JoinColumn(name = "student_id"))
	private Set<Student> students = new HashSet<>();

	protected CourseClass() {
	}

	public CourseClass(String classCode, String courseCode, String courseName, String semester, Lecturer lecturer,
			String externalId) {
		this.classCode = classCode;
		this.courseCode = courseCode;
		this.courseName = courseName;
		this.semester = semester;
		this.lecturer = lecturer;
		this.externalId = externalId;
	}

	public Long getId() {
		return id;
	}

	public String getClassCode() {
		return classCode;
	}

	public String getCourseCode() {
		return courseCode;
	}

	public String getCourseName() {
		return courseName;
	}

	public String getSemester() {
		return semester;
	}

	public Lecturer getLecturer() {
		return lecturer;
	}

	public String getExternalId() {
		return externalId;
	}

	public Set<Student> getStudents() {
		return Collections.unmodifiableSet(students);
	}

	public void enrollStudent(Student student) {
		if (student != null) {
			this.students.add(student);
		}
	}

	/**
	 * Updates synchronized course class metadata without disturbing existing
	 * enrollments, assignments, or student groups (UC19).
	 *
	 * @author @Sonsiunhan
	 */
	public void updateSyncedInfo(String courseCode, String courseName, String semester, Lecturer lecturer,
			String externalId) {
		this.courseCode = courseCode;
		this.courseName = courseName;
		this.semester = semester;
		this.lecturer = lecturer;
		this.externalId = externalId;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof CourseClass other)) {
			return false;
		}
		return classCode != null && Objects.equals(classCode, other.classCode);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(classCode);
	}
}
