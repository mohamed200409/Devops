# Mi-validation : pipeline Jenkins Spring Boot

Le code est dans le dépôt personnel https://github.com/mohamed200409/Devops,
branche `master`. Le job Jenkins `pipeline` utilise **Pipeline script from SCM**,
Git, branche `*/master`, et le fichier `Jenkinsfile` à la racine.

## Les cinq étapes

| Étape | Action |
| --- | --- |
| Checkout | `checkout scm` récupère le dépôt configuré dans Jenkins. |
| Build | `mvn -B -ntp clean package -DskipTests` compile et produit le JAR. |
| Tests | `mvn -B -ntp test` exécute le test Spring Boot et publie le rapport JUnit. |
| Docker Build | Le Dockerfile copie le JAR dans une image Java 17, avec un utilisateur non root. Le JAR est aussi archivé dans Jenkins. |
| Docker Push | Jenkins se connecte avec son identifiant Docker Hub existant et publie les tags `<build>-<commit>` et `latest`. |

Image : `mohamedlaidmansour/gestion-projets-backend`.
L'identifiant Jenkins utilisé est de type **Username with password** ; son ID
est référencé dans le Jenkinsfile. Aucun mot de passe n'est stocké dans Git.
La configuration de connexion Docker temporaire est supprimée après le build.

## Tests et base de données

Le test existant `BackendApplicationTests.contextLoads` active le profil `test`.
H2, dépendance limitée au scope `test`, fournit une base en mémoire en mode MySQL.
L'application conserve sa configuration MySQL normale à l'exécution.
Ce test vérifie le chargement du contexte Spring et les mappings JPA ; il ne
remplace pas une validation complète contre MySQL.

## Présentation au professeur

1. Ouvrir le dépôt personnel et montrer `Jenkinsfile`, `Dockerfile` et `backend/src`.
2. Ouvrir http://192.168.33.10:8080/job/pipeline/ et montrer la configuration SCM.
3. Cliquer sur **Lancer un build** puis montrer les cinq étapes réussies.
4. Ouvrir les résultats des tests et le JAR archivé.
5. Ouvrir https://hub.docker.com/r/mohamedlaidmansour/gestion-projets-backend/tags
   pour montrer les tags publiés.

## Exécution de l'image

Avec une base MySQL accessible depuis le conteneur :

```sh
docker run --rm -p 8081:8080 \
  -e SPRING_DATASOURCE_URL='jdbc:mysql://MYSQL_HOST:3306/test_db?createDatabaseIfNotExist=true' \
  -e SPRING_DATASOURCE_USERNAME='MYSQL_USER' \
  -e SPRING_DATASOURCE_PASSWORD='MYSQL_PASSWORD' \
  mohamedlaidmansour/gestion-projets-backend:latest
```

Remplacer les valeurs MySQL par celles de l'environnement. Dans un conteneur,
`localhost` désigne le conteneur lui-même. Le port hôte 8081 évite le conflit avec Jenkins.

## Webhook facultatif

Le webhook n'est pas nécessaire pour les cinq étapes obligatoires. Il n'est pas
configuré ici : l'adresse privée `192.168.33.10` n'est pas joignable depuis GitHub.
Un webhook nécessite une URL Jenkins accessible à GitHub, terminée par
`/github-webhook/`, ainsi que l'option **GitHub hook trigger for GITScm polling**.
Le pipeline peut déjà être déclenché manuellement depuis Jenkins.
