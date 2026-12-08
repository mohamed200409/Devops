package tn.esprit.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tn.esprit.backend.entity.ProjetDetaille;
import java.time.LocalDate;

/** Only the editable API fields are accepted; persistence relationships are not bound. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjetDetailleRequest(Long id, String description, String technologie, Double coutProvisoire, LocalDate dateDebut) {
    public ProjetDetaille toEntity() {
        return ProjetDetaille.builder().id(id).description(description).technologie(technologie)
                .coutProvisoire(coutProvisoire).dateDebut(dateDebut).build();
    }
}
