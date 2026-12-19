package com.ooad.portal.persistence.repository.services;

import com.ooad.portal.services.filestorage.FileMetadata;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link FileMetadata} records.
 *
 * @author @Sonsiunhan
 */
public interface FileMetadataRepository extends JpaRepository<FileMetadata, Long> {

	Optional<FileMetadata> findByObjectKey(String objectKey);

	List<FileMetadata> findByUploadedById(Long userId);
}
