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

## Webhook GitHub

Le déclencheur `githubPush()` est versionné dans le Jenkinsfile. Il correspond
à **GitHub hook trigger for GITScm polling** dans la configuration Jenkins.

GitHub ne peut pas joindre directement l'adresse privée de la VM. Un relais
Smee transmet les événements `push` du dépôt à
`http://127.0.0.1:8080/github-webhook/` depuis un conteneur dans la VM.
Seuls les événements sont relayés ; l'interface d'administration de Jenkins
n'est pas exposée sur Internet. Les métadonnées des pushes passent par Smee.
Cette configuration sert au TP et à la démonstration locale.

Le conteneur `jenkins-webhook-relay` redémarre automatiquement avec Docker,
sauf s'il a été arrêté manuellement. La VM et sa connexion Internet doivent
rester actives pour recevoir les événements. Le canal est enregistré dans les
paramètres du webhook GitHub et du conteneur, sans être publié dans ce dépôt.

Dans la VM, pour vérifier le relais :

```sh
sudo docker ps --filter name=jenkins-webhook-relay
sudo docker logs --tail 20 jenkins-webhook-relay
```

Pour tester : modifier un fichier et pousser un commit sur `master`, puis
ouvrir le pipeline Jenkins. Le nouveau build doit indiquer
**Started by GitHub push**. Les livraisons sont consultables dans GitHub,
**Settings > Webhooks**, et le **GitHub Hook Log** du job montre la réception.

Les sources du relais sont dans `infra/webhook-relay/`. Pour le recréer dans
un autre environnement local, utiliser l'URL du canal configuré dans GitHub :

```sh
sudo docker build --network host -t jenkins-webhook-relay:5.0.0 infra/webhook-relay
sudo docker run -d --name jenkins-webhook-relay --restart unless-stopped \
  --network host --read-only --cap-drop ALL --security-opt no-new-privileges \
  jenkins-webhook-relay:5.0.0 \
  --url "$SMEE_CHANNEL_URL" --target 'http://127.0.0.1:8080/github-webhook/?relay=smee'
```

Le paramètre `relay=smee` conserve le slash final requis par Jenkins :
Smee 5.0.0 retire sinon ce slash, ce qui provoque une redirection HTTP.

Référence : https://docs.github.com/en/webhooks/using-webhooks/handling-webhook-deliveries
