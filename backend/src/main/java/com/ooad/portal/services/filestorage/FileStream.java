package com.ooad.portal.services.filestorage;

import java.util.Objects;

/**
 * Value object pairing persisted {@link FileMetadata} with its
 * integrity-verified binary payload ([7] §6.2.4.2).
 *
 * @author @Sonsiunhan
 */
public record FileStream(FileMetadata metadata, byte[] content) {

	public FileStream {
		Objects.requireNonNull(metadata, "metadata must not be null");
		Objects.requireNonNull(content, "content must not be null");
		content = content.clone();
	}

	@Override
	public byte[] content() {
		return content.clone();
	}
}
