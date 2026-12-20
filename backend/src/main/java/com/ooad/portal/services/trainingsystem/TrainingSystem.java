package com.ooad.portal.services.trainingsystem;

import java.util.List;

/**
 * Public read-only adapter port representing the external university
 * {@code TrainingSystem} for academic data synchronization (UC19, [7]).
 *
 * @author @Sonsiunhan
 */
public interface TrainingSystem {

	/**
	 * Fetches a complete read-only {@link AcademicSnapshot} for the requested
	 * semester.
	 *
	 * @author @Sonsiunhan
	 */
	AcademicSnapshot fetchSemesterSnapshot(String semester);

	/**
	 * Returns all semester codes currently available in the external training
	 * system.
	 *
	 * @author @Sonsiunhan
	 */
	List<String> listAvailableSemesters();
}
