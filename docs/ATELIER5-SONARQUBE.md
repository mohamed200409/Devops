# Atelier 5 : SonarQube et Jenkins

Le job `Pipeline-SonarQube` utilise le fichier `Jenkinsfile.sonarqube`,
dans la branche `master` de ce depot.

## Les six etapes

1. **GIT** : Jenkins recupere le code de GitHub.
2. **Build** : Maven compile le code Java.
3. **Tests** : Maven execute les tests. JaCoCo mesure les lignes executees
   par ces tests et produit le rapport `backend/target/site/jacoco/index.html`.
4. **SonarQube** : le scanner Maven analyse le code et envoie le resultat
   au serveur SonarQube.
5. **Quality Gate** : Jenkins attend la fin du traitement SonarQube puis
   verifie ses criteres. Si le controle echoue, Package ne s'execute pas.
6. **Package** : Maven cree le JAR Spring Boot. Jenkins conserve ce fichier
   dans les artefacts du build.

Le job `pipeline` et son `Jenkinsfile` conservent les etapes Docker du
premier atelier, avec publication sur Docker Hub.

## Configuration Jenkins

- Plugin : SonarQube Scanner for Jenkins.
- Serveur dans System : nom `SonarQube`, URL `http://192.168.33.10:9000`.
- Credential : Secret text `sonar-token`, selectionne pour ce serveur.
- Tools : installation nommee `SonarScanner`. Le pipeline Maven emploie
  directement le plugin Maven ; il n'a pas besoin d'appeler le scanner CLI.
- Definition du job : Pipeline script from SCM, Git, depot
  `https://github.com/mohamed200409/Devops.git`, branche `*/master`,
  Script Path `Jenkinsfile.sonarqube`.

Le token est fourni par Jenkins pendant l'execution. Il ne doit etre mis
ni dans le POM, ni dans un Jenkinsfile, ni dans une capture partagee.

## Pourquoi le retour de SonarQube est different du TP

Cette version de SonarQube refuse les webhooks vers les adresses privees,
dont celle de la VM. Pour conserver cette protection, le script
`.ci/wait_sonar_task.py` interroge le serveur configure dans Jenkins.
Il attend au maximum cinq minutes, puis l'etape native
`waitForQualityGate abortPipeline: true` controle le resultat.
Il ne modifie aucun seuil du Quality Gate.

Ce retour SonarQube vers Jenkins est distinct du webhook GitHub, qui
declenche le premier pipeline lorsqu'un nouveau commit est pousse.

## Lire les resultats

- **Quality Gate** : respecte ou non les criteres du projet.
- **Bugs / fiabilite** : erreurs potentielles du programme.
- **Vulnerabilites / securite** : problemes de securite identifies.
- **Code smells / maintenabilite** : code plus difficile a comprendre
  ou a modifier.
- **Coverage** : part du code executee par les tests ; un test de
  demarrage seul ne valide pas tous les cas metier.
- **Duplications** : proportion de code copie.
- **Dette technique** : estimation du temps de correction, pas du temps
  deja passe sur le projet.

Dans Jenkins, ouvrir le job puis **Build Now / Lancer un build**.
Consulter la console et les six etapes. Dans SonarQube, ouvrir le projet
`Gestion des projets` (cle `gestion-projets-backend`) pour ses mesures.
