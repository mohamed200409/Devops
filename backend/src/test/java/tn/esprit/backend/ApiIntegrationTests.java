package tn.esprit.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tn.esprit.backend.repository.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Real HTTP requests exercise controllers, DTO mapping, services and the H2 database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApiIntegrationTests {
    @LocalServerPort
    private int port;
    @Autowired private ProjetDetailleRepository details;
    @Autowired private EquipeRepository equipes;
    @Autowired private ProjetRepository projets;
    @Autowired private EntrepriseRepository entreprises;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    @BeforeEach
    void resetDatabase() {
        details.deleteAll();
        equipes.deleteAll();
        projets.deleteAll();
        entreprises.deleteAll();
    }

    static Stream<Arguments> resources() {
        return Stream.of(
                Arguments.of("entreprise", "\"nom\":\"Esprit\",\"adresse\":\"Tunis\"", "\"nom\":\"Modifie\",\"adresse\":\"Sousse\"", "Modifie"),
                Arguments.of("equipe", "\"nom\":\"Dev\",\"specialite\":\"Java\"", "\"nom\":\"Modifie\",\"specialite\":\"CI\"", "Modifie"),
                Arguments.of("projet", "\"sujet\":\"Initial\"", "\"sujet\":\"Modifie\"", "Modifie"),
                Arguments.of("projet-detaille", "\"description\":\"Initial\",\"technologie\":\"Java\",\"coutProvisoire\":10.0,\"dateDebut\":\"2026-12-08\"",
                        "\"description\":\"Modifie\",\"technologie\":\"Spring\",\"coutProvisoire\":20.0,\"dateDebut\":\"2026-12-09\"", "Modifie"));
    }

    @ParameterizedTest
    @MethodSource("resources")
    void crudPersistsChangesAndCreateCannotOverwriteAnExistingId(String resource, String initial, String updated, String expected) throws Exception {
        long id = create(resource, initial);
        assertThat(request("GET", "/" + resource + "/get/" + id, null).body()).contains("\"id\":" + id);
        assertThat(request("GET", "/" + resource + "/all", null).body()).contains("\"id\":" + id);
        HttpResponse<String> update = request("PUT", "/" + resource + "/update", "{\"id\":" + id + "," + updated + "}");
        assertThat(update.statusCode()).isEqualTo(200);
        assertThat(request("GET", "/" + resource + "/get/" + id, null).body()).contains(expected);
        // A client-controlled ID on POST must not overwrite the first record.
        long secondId = create(resource, "\"id\":" + id + "," + initial);
        assertThat(secondId).isNotEqualTo(id);
        assertThat(request("GET", "/" + resource + "/get/" + id, null).body()).contains(expected);
        assertThat(request("DELETE", "/" + resource + "/delete/" + id, null).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/" + resource + "/all", null).body()).doesNotContain("\"id\":" + id + ",");
    }

    @Test
    void assignsAndFindsTeamsByEnterpriseWithoutEditingTheReferencedEnterprise() throws Exception {
        long entreprise = create("entreprise", "\"nom\":\"Original\",\"adresse\":\"Tunis\"");
        long equipe = create("equipe", "\"nom\":\"Dev\",\"specialite\":\"Java\"");
        assertThat(request("PUT", "/equipe/assign-entreprise/" + equipe + "/" + entreprise, "{}").statusCode()).isEqualTo(200);
        assertThat(request("GET", "/equipe/by-entreprise/" + entreprise, null).body()).contains("\"id\":" + equipe);
        long referenceTeam = create("equipe", "\"nom\":\"Reference\",\"specialite\":\"CI\",\"entreprise\":{\"id\":" + entreprise + ",\"nom\":\"Attacker\"}");
        assertThat(equipes.findById(referenceTeam).orElseThrow().getEntreprise().getId()).isEqualTo(entreprise);
        assertThat(entreprises.findById(entreprise).orElseThrow().getNom()).isEqualTo("Original");
    }

    @Test
    void assignsAProjectToATeam() throws Exception {
        long equipe = create("equipe", "\"nom\":\"Dev\",\"specialite\":\"Java\"");
        long projet = create("projet", "\"sujet\":\"CI\"");
        assertThat(request("PUT", "/equipe/assign-projet/" + equipe + "/" + projet, "{}").statusCode()).isEqualTo(200);
        // Verify the join table through an independent database query.
        assertThat(joinCount(equipe, projet)).isEqualTo(1L);
    }

    @Autowired private jakarta.persistence.EntityManager entityManager;

    private Long joinCount(long equipe, long projet) {
        return entityManager.createQuery("select count(p) from Equipe e join e.projets p where e.id = :equipe and p.id = :projet", Long.class)
                .setParameter("equipe", equipe).setParameter("projet", projet).getSingleResult();
    }

    @Test
    void assignsAndFindsProjectDetails() throws Exception {
        long projet = create("projet", "\"sujet\":\"CI\"");
        long detail = create("projet-detaille", "\"description\":\"API\",\"technologie\":\"Java\",\"coutProvisoire\":10.0,\"dateDebut\":\"2026-12-08\"");
        assertThat(request("PUT", "/projet-detaille/assign-projet/" + detail + "/" + projet, "{}").statusCode()).isEqualTo(200);
        assertThat(request("GET", "/projet-detaille/by-projet/" + projet, null).body()).contains("\"description\":\"API\"");
        assertThat(details.findById(detail).orElseThrow().getProjet().getId()).isEqualTo(projet);
    }

    @ParameterizedTest
    @ValueSource(strings = {"entreprise", "equipe", "projet", "projet-detaille"})
    void acceptsAngularOriginAndRejectsAnUntrustedOrigin(String resource) throws Exception {
        HttpResponse<String> allowed = preflight(resource, "http://localhost:4200");
        assertThat(allowed.statusCode()).isEqualTo(200);
        assertThat(allowed.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:4200");
        HttpResponse<String> refused = preflight(resource, "https://untrusted.example");
        assertThat(refused.statusCode()).isEqualTo(403);
        assertThat(refused.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    private HttpResponse<String> preflight(String resource, String origin) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/" + resource + "/add"))
                .timeout(Duration.ofSeconds(20)).header("Origin", origin)
                .header("Access-Control-Request-Method", "POST")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private long create(String resource, String fields) throws Exception {
        HttpResponse<String> response = request("POST", "/" + resource + "/add", "{" + fields + "}");
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        var match = Pattern.compile("\"id\":(\\d+)").matcher(response.body());
        assertThat(match.find()).as(response.body()).isTrue();
        return Long.parseLong(match.group(1));
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
