package com.ooad.portal.application.academicintegration.internal;

import com.ooad.portal.application.academicintegration.IAcademicIntegration;
import com.ooad.portal.application.academicintegration.dto.response.SyncResult;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Subsystem proxy implementing {@link IAcademicIntegration} and delegating to
 * {@link AcademicDataSyncService} ([7]).
 *
 * @author @Sonsiunhan
 */
@Service
class AcademicIntegrationProxy implements IAcademicIntegration {

	private final AcademicDataSyncService academicDataSyncService;

	AcademicIntegrationProxy(AcademicDataSyncService academicDataSyncService) {
		this.academicDataSyncService = academicDataSyncService;
	}

	@Override
	public SyncResult syncAcademicData(String semester, Long actorUserId, String sourceIp) {
		return academicDataSyncService.syncAcademicData(semester, actorUserId, sourceIp);
	}

	@Override
	public List<String> listAvailableSemesters() {
		return academicDataSyncService.listAvailableSemesters();
	}

	@Override
	public List<SyncResult> getRecentSyncHistory() {
		return academicDataSyncService.getRecentSyncHistory();
	}
}
