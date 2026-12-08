# Corrections securite et couverture - 8 decembre 2026

Validation isolee avant publication : 12 tests, 0 echec et 0 erreur.
JaCoCo : 91 lignes couvertes sur 93 (97,8 %), 2 branches couvertes sur 2.
Le controle Maven de couverture minimale de 80 % passe.
Les resultats SonarQube sont a consulter dans la derniere analyse Jenkins.

## Ce qui change

- Les huit routes POST/PUT recoivent des DTO `*Request`, avec une liste
  explicite de champs modifiables, au lieu de recevoir des entites JPA.
- Un POST ignore l'identifiant fourni par le client : il cree une nouvelle
  ligne et ne peut plus ecraser une ligne existante par son identifiant.
- Une reference d'entreprise ne contient qu'un identifiant. Le nom et
  les autres champs d'une entreprise imbriquee ne sont pas modifies.
- Les quatre controleurs autorisent uniquement l'origine du frontend local
  `http://localhost:4200`, au lieu de toutes les origines (`*`). Si le frontend
  est deploye ailleurs, remplacer cette origine par son URL exacte.
- Les listes initialisees des entites conservent leur valeur par defaut
  lors de la construction avec Lombok `@Builder.Default`.

Les routes et les champs utilises par le frontend restent disponibles.
Les affectations equipe/entreprise, equipe/projet et detail/projet passent
par leurs routes dediees.

## Comment les tests prouvent le comportement

`ApiIntegrationTests` demarre le backend sur un port aleatoire et execute
de vraies requetes HTTP avec une base H2 de test isolee du MySQL applicatif.

- Cycle creation, lecture, liste, modification et suppression pour les
  quatre ressources, avec verification des valeurs enregistrees.
- Tentative d'ecrasement par un identifiant fourni sur POST.
- Affectations et recherches par entreprise ou projet, avec verification
  des relations dans la base.
- Tentative de modification d'une entreprise par une reference imbriquee.
- Preflight CORS accepte pour Angular et refuse pour une origine tierce,
  pour les quatre ressources.

JaCoCo mesure le code reellement execute. Aucune exclusion de couverture
n'a ete ajoutee. Le controle Maven echoue si la couverture des lignes
mesuree apres les tests descend sous 80 %.

Depuis le dossier `backend`, lancer `mvn clean verify`. Lire ensuite
`target/site/jacoco/index.html` et `target/surefire-reports/`.
Pour SonarQube, lancer le job Jenkins `Pipeline-SonarQube`.
Les seuils et les regles SonarQube ne sont pas abaisses ni desactives.

Ces changements corrigent les alertes identifiees et renforcent les tests.
Ils ne remplacent pas une authentification et des controles d'autorisation
si l'application doit etre ouverte a plusieurs utilisateurs en production.

Reference CORS Spring : https://docs.spring.io/spring/reference/7.0/web/webmvc-cors.html
