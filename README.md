# Analyse de la qualité du code avec SonarQube dans une chaîne CI/CD

Projet Java Maven, SonarQube avec Docker, scanner, tests JUnit 5, JaCoCo et GitHub Actions.

## 1. Prérequis

- JDK 17 ou supérieur, Maven 3, Docker Desktop ou Docker Engine avec Compose.
- Compte GitHub.

Extraction du ZIP : ouvrir un terminal dans le répertoire contenant pom.xml.

## 2. Vérification rapide sans Maven ni Docker

Avec un JDK, exécuter :

```bash
java scripts/LocalCheck.java
java -cp target/classes com.example.App
```

Le premier script compile le vrai code avec le JDK installé, exécute App.main et vérifie sa sortie. Il ne remplace ni les tests JUnit, ni l'analyse SonarQube.

## 3. Compiler et tester avec Maven

```bash
mvn clean verify
java -cp target/classes com.example.App
```

Sortie attendue : Bonjour puis Au revoir. Le test JUnit contrôle précisément cette sortie. JaCoCo génère le rapport XML target/site/jacoco/jacoco.xml.

## 4. Lancer SonarQube localement

```bash
docker compose up -d
docker compose ps
docker compose logs -f sonarqube
```

Ouvrir http://localhost:9000 après le démarrage complet. Première connexion admin / admin, puis changer le mot de passe. Créer un projet manuellement : clé mon-app-qualite, nom Mon Application Qualité. Générer un token d'analyse dans My Account > Security > Tokens ; ne jamais le committer.

Le compose utilise la base intégrée H2 pour un laboratoire uniquement et écoute sur localhost. Les volumes conservent les données. Si Elasticsearch indique une limite mémoire, vérifier les ressources Docker et les prérequis de votre version. Pour arrêter : docker compose down.

## 5. Analyse SonarQube

Dans PowerShell, définir la variable d'environnement SONAR_TOKEN avec le token généré. Dans Bash, utiliser un export de la variable SONAR_TOKEN (saisir la valeur localement, pas dans le dépôt).

Puis lancer dans le dossier du projet :

```bash
mvn -B clean verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.qualitygate.wait=true
```

Alternative avec SonarScanner CLI installé :

```bash
mvn clean verify
sonar-scanner -Dsonar.host.url=http://localhost:9000
```

Le fichier sonar-project.properties indique les sources, tests, classes compilées et rapport JaCoCo. Dans l'interface SonarQube : Projects > Mon Application Qualité. Voir les problèmes dans Issues, la couverture et le statut du Quality Gate.

## 6. Quality Gate

Sélectionner Sonar way dans Quality Gates et l'assigner au projet. Les critères effectifs sont ceux de votre installation ; par exemple, on peut configurer un seuil de couverture de 80 % du nouveau code et de duplication de 3 %. L'option sonar.qualitygate.wait=true attend le résultat et fait échouer l'analyse CI en cas de Gate non validé.

## 7. GitHub Actions

Le workflow .github/workflows/sonarqube.yml compile et teste sur les pushes main/develop et PR vers main. La version Community du lab est utilisée pour l'analyse de la branche principale : l'étape Sonar est limitée aux pushes sur main, car l'analyse de branches/PR dépend de l'édition. Les PR sont toujours testées. Pour une édition compatible, adapter cette condition et configurer l'analyse PR.

Sur GitHub :

- Settings > Secrets and variables > Actions > Secrets : créer SONAR_TOKEN.
- Onglet Variables : créer SONAR_HOST_URL avec une URL joignable depuis le runner.
- Un runner hébergé par GitHub ne peut PAS accéder au localhost de votre PC. Pour SonarQube local, lancer l'analyse localement ou utiliser un runner privé de confiance ayant accès au serveur ; ne pas exposer ce serveur de laboratoire sur Internet. Sur un runner hébergé, utiliser une instance SonarQube distante sécurisée et joignable.

Créer un dépôt vide puis :

```bash
git init -b main
git add .
git commit -m "feat: projet Java et pipeline SonarQube"
git remote add origin https://github.com/VOTRE-USERNAME/mon-app-qualite.git
git push -u origin main
```

Consulter Actions > SonarQube Analysis. Pour les merges, protéger la branche principale et exiger les checks adaptés (analyse PR si édition compatible).

## 8. Introduire et corriger des défauts volontaires

Le fichier App.java contient volontairement une variable inutilisée. Dans exemples-defauts, trois versions du fichier illustrent :

- une division par zéro (bug) ;
- un mot de passe fictif en clair (risque à examiner) ;
- des variables inutilisées (code smells).

Sur une branche de test, remplacer temporairement src/main/java/com/example/App.java par le contenu d'une variante, puis lancer mvn clean verify. Les tests existants peuvent échouer car le comportement a changé. Pour analyser les variantes avec SonarQube, utiliser un projet de test et compiler avec mvn clean compile ; l'utilité est d'observer les issues et leurs règles, non de fusionner ces défauts.

Pour restaurer App.java, copier la version d'origine fournie ou exécuter git restore src/main/java/com/example/App.java si elle a été committée. Relancer les tests et l'analyse.

Pour montrer une couverture faible, modifier les tests dans une branche séparée et regénérer JaCoCo. Ne pas inventer de métriques : elles dépendent du code et de la configuration de SonarQube.

## 9. État de validation

Le contrôle Java local peut être exécuté sans dépendances. Maven et Docker n'étaient pas disponibles dans l'environnement de préparation : les tests JUnit, l'analyse SonarQube et le Quality Gate réel restent à effectuer sur votre machine.
