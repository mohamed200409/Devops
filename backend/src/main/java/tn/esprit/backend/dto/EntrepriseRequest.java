package tn.esprit.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tn.esprit.backend.entity.Entreprise;

/** Only the editable API fields are accepted; persistence relationships are not bound. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EntrepriseRequest(Long id, String nom, String adresse) {
    public Entreprise toEntity() {
        return Entreprise.builder().id(id).nom(nom).adresse(adresse).build();
    }
}
