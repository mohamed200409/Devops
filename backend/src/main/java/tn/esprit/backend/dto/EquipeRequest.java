package tn.esprit.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Entreprise;

/** Only the editable API fields are accepted; persistence relationships are not bound. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EquipeRequest(Long id, String nom, String specialite, EntityReference entreprise) {
    public Equipe toEntity() {
        return Equipe.builder().id(id).nom(nom).specialite(specialite)
                .entreprise(entreprise == null ? null : Entreprise.builder().id(entreprise.id()).build()).build();
    }
}
