# InspectPro Platform

**InspectPro** est une plateforme complète de gestion de flotte et d'inspection de véhicules, structurée en monorepo regroupant trois applications : une API REST Spring Boot, un client lourd d'administration JavaFX et une application mobile Android destinée aux inspecteurs sur le terrain.

---

## Architecture du projet

```mermaid
flowchart LR
    Mobile["📱 Mobile Android (Java)\nInspecteurs terrain"] -->|HTTP REST / Multipart| Backend["⚙️ Backend Spring Boot\nPort 8081"]
    Desktop["🖥️ Desktop JavaFX (Java 21)\nAdministration"] -->|HTTP REST / JSON| Backend
    Backend -->|JPA / Hibernate| DB[("🗄️ MySQL\ninspectpro_db")]
    Backend -->|Stockage local| Uploads["📁 uploads/\nPhotos d'inspection"]
```

### Structure du monorepo

```text
InspectPro-Platform/
├── inspectpro-backend/    # API REST Spring Boot 3.3.5 (Java 21, Maven, MySQL) — Port 8081
├── inspectpro-desktop/    # Client lourd d'administration JavaFX 21 (Java 21, Maven)
├── inspectpro-mobile/     # Application mobile Android (Java 11, Gradle, Retrofit)
├── .gitignore
└── README.md
```

### Stack technique

| Module | Technologies principales | Outil de build | Port / Cible |
| :--- | :--- | :--- | :--- |
| **Backend** (`inspectpro-backend`) | Java 21, Spring Boot 3.3.5, Spring Web, Spring Data JPA, MySQL Connector | Maven | `http://localhost:8081` |
| **Desktop** (`inspectpro-desktop`) | Java 21, JavaFX 21.0.4 (Controls, FXML), Jackson 2.17.2 | Maven (`javafx-maven-plugin`) | Application bureautique |
| **Mobile** (`inspectpro-mobile`) | Java 11, Android SDK (`minSdk 24`, `targetSdk 36`), Material, Retrofit 2, Gson, Glide | Gradle (Kotlin DSL) | Android (Émulateur / Appareil) |

---

## Prérequis

Avant de lancer le projet, assurez-vous d'avoir installé :

- **JDK 21** (recommandé pour le Backend et le Desktop ; utilisé aussi par Gradle/Android Studio)
- **Apache Maven 3.9+**
- **MySQL 8.x** (ou XAMPP / WAMP / Docker MySQL) actif sur le port `3306`
- **Android Studio** (avec Android SDK 36 et un émulateur ou appareil physique)
- **Git**

---

## Lancement rapide (Quickstart)

### 1. Base de données MySQL

Créez la base de données `inspectpro_db` dans votre serveur MySQL local :

```sql
CREATE DATABASE IF NOT EXISTS inspectpro_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Vérifiez si nécessaire les identifiants de connexion dans `inspectpro-backend/src/main/resources/application.properties` :

```properties
server.port=8081
spring.datasource.url=jdbc:mysql://localhost:3306/inspectpro_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=
```

> Les tables sont créées et mises à jour automatiquement au démarrage grâce à `spring.jpa.hibernate.ddl-auto=update`.

---

### 2. Backend Spring Boot (Port `8081`)

Depuis la racine du projet :

```bash
cd inspectpro-backend
mvn spring-boot:run
```

L'API est accessible sur : `http://localhost:8081`

Les fichiers téléversés (photos d'inspection, max `15 MB` par fichier / `50 MB` par requête) sont stockés localement dans `inspectpro-backend/uploads/`.

---

### 3. Application Desktop JavaFX

Assurez-vous que le **Backend est démarré** sur le port `8081`, puis lancez le client d'administration :

```bash
cd inspectpro-desktop
mvn javafx:run
```

*(Classe principale configurée : `com.inspectpro.desktop.Launcher`)*

---

### 4. Application Mobile Android (Java)

1. Ouvrez le dossier `inspectpro-mobile/` dans **Android Studio**.
2. Laissez Gradle synchroniser les dépendances (`local.properties` sera généré automatiquement avec le chemin de votre SDK Android).
3. Vérifiez l'URL de l'API backend selon votre environnement d'exécution :
   - **Émulateur Android** : `http://10.0.2.2:8081/`
   - **Appareil physique (même réseau Wi-Fi)** : `http://<IP_LOCALE_DE_VOTRE_PC>:8081/`
4. Lancez l'application depuis Android Studio (**Run `app`**) ou compilez l'APK de debug en ligne de commande :

```bash
cd inspectpro-mobile
# Windows (PowerShell / CMD)
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

---

## Bonnes pratiques pour l'équipe

- **Fichiers ignorés** : les répertoires de build (`target/`, `build/`, `.gradle/`), les configurations IDE (`.idea/`, `*.iml`, `local.properties`), les artefacts compilés (`*.apk`, `*.aab`), les logs (`*.log`) et les médias téléversés (`uploads/*`, sauf `uploads/.gitkeep`) sont exclus de Git via le `.gitignore` racine.
- **Ordre de démarrage recommandé** :
  1. Serveur MySQL (`3306`)
  2. `inspectpro-backend` (`8081`)
  3. `inspectpro-desktop` et/ou `inspectpro-mobile`

