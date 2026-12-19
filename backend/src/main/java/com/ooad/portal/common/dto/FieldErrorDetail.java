package com.ooad.portal.common.dto;

/**
 * Immutable detail describing a single field validation error.
 *
 * @author @Sonsiunhan
 */
public record FieldErrorDetail(String field, String message) {
}
