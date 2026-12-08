package tn.esprit.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A relationship reference accepts an identifier, never editable nested entities. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EntityReference(Long id) {
}
