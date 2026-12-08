package tn.esprit.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tn.esprit.backend.entity.Projet;

/** Only the editable API fields are accepted; persistence relationships are not bound. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjetRequest(Long id, String sujet) {
    public Projet toEntity() {
        return Projet.builder().id(id).sujet(sujet).build();
    }
}
