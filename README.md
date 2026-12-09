# SpeakUp — apprendre l'anglais (A0 → C1)

App Android personnelle pour passer de débutant à autonome à l'oral, en 20 à 30 min/jour.
Kotlin + Jetpack Compose, données 100 % sur le téléphone (SQLite), APK construit par GitHub Actions.

## Ce qui marche aujourd'hui (v0.1)

- Parcours : unité 1 du niveau A0, « Se présenter » (4 leçons, 28 exercices), qui se débloquent dans l'ordre.
- 3 types d'exercices :
  - **Écouter et choisir** : lecture par la synthèse vocale d'Android, avec un mode lent.
  - **Traduire FR → EN** : remettre les mots dans l'ordre, avec des mots pièges.
  - **Répéter à voix haute** : reconnaissance vocale d'Android, score mot à mot (vert = bon, orange = proche, rouge = raté).
- Un exercice raté revient une fois en fin de leçon.
- XP, XP du jour et série de jours (🔥). Chaque tentative est enregistrée en base pour les futures stats.

## Structure

```
app/src/main/
  assets/content/*.json      contenu des leçons (1 fichier = 1 unité)
  java/com/speakup/english/
    AppConfig.kt             accent (en-US), seuil oral, XP
    data/                    modèle JSON, chargement, progression SQLite
    speech/                  synthèse vocale, reconnaissance, score de prononciation
    ui/                      écrans Compose et exercices
app/src/test/                tests JVM : score, contenu, série
.github/workflows/android.yml  tests + APK signé
```

## Développer dans IntelliJ IDEA

1. Ouvrir le dossier `english-app` (File › Open). IntelliJ importe le projet Gradle.
2. **Gradle JVM = JDK 21** (Settings › Build Tools › Gradle). Ne prends pas le JDK 25 intégré à IntelliJ : Gradle 8.14 ne le supporte pas.
3. **SDK Android** : le plugin Android d'IntelliJ propose de l'installer (SDK Platform 36). Tu peux aussi installer les « command-line tools » et lancer `sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"`. Le chemin du SDK va dans `local.properties` (`sdk.dir=C:\\Users\\...\\Android\\Sdk`), un fichier qui n'est pas versionné.
4. Pour tester sur le A16 : activer les options développeur et le débogage USB, brancher le téléphone, puis lancer `./gradlew installDebug` ou le bouton Run.
   Le build debug s'installe à côté de la version release (suffixe `.debug`), sans toucher à ta progression.

Tests : `./gradlew testDebugUnitTest`

## Ajouter du contenu

Un fichier JSON par unité dans `app/src/main/assets/content/`. Nomme-le `<niveau>-u<NN>-<thème>.json`, par exemple `a0-u02-les-nombres.json`.

```json
{
  "id": "a0-u02", "level": "A0", "title": "Les nombres", "subtitle": "…",
  "lessons": [
    { "id": "a0-u02-l1", "title": "De 1 à 10", "exercises": [
      { "type": "listen_choose", "id": "a0-u02-l1-e1", "audio": "Three.", "choices": ["Trois", "Treize", "Trente"], "answer": 0 },
      { "type": "reorder", "id": "a0-u02-l1-e2", "prompt": "J'ai deux frères.", "answer": "I have two brothers.", "distractors": ["am", "to"] },
      { "type": "speak", "id": "a0-u02-l1-e3", "text": "Thirteen.", "translation": "Treize.", "tip": "Accent sur -TEEN." }
    ]}
  ]
}
```

- `answer` (pour listen_choose) : l'index du bon choix, à partir de 0.
- `tip` (facultatif) : une astuce affichée après la réponse.
- `distractors` : ne doivent jamais faire partie de la réponse.

`ContentTest` vérifie le contenu à chaque build CI : identifiants uniques, index valides, distracteurs absents de la réponse.

## Signature et build par GitHub Actions

Le workflow lance les tests, puis construit un **APK release signé**, téléchargeable dans l'onglet Actions (artefact `speakup-0.1.N`).
Sur un tag `v*` (par exemple `git tag v0.2.0 && git push --tags`), l'APK est aussi publié dans une GitHub Release.

**Mise en place, une seule fois :**

1. `powershell -ExecutionPolicy Bypass -File scripts\create-keystore.ps1` crée `~\speakup-release.jks` et copie son contenu en base64 dans le presse-papiers.
2. Dans le dépôt GitHub, va dans Settings › Secrets and variables › Actions et crée ces 4 secrets :
   - `KEYSTORE_BASE64` : colle le presse-papiers.
   - `KEYSTORE_PASSWORD` : le mot de passe choisi.
   - `KEY_ALIAS` : `speakup`.
   - `KEY_PASSWORD` : le même mot de passe.
3. **Sauvegarde le fichier .jks ailleurs** (clé USB, cloud perso). Si tu le perds, les nouvelles versions ne pourront plus s'installer par-dessus l'ancienne : il faudrait désinstaller l'app et tu perdrais ta progression.

Le `versionCode` est le numéro de run GitHub : il augmente toujours, donc chaque APK s'installe comme une mise à jour.

## Installer sur le Samsung A16

1. Télécharge l'APK depuis l'onglet Actions (fichier zip) ou depuis une Release.
2. Autorise « Installer des applis inconnues » pour ton navigateur ou ton gestionnaire de fichiers.
3. Avant le premier lancement :
   - Réglages › Gestion globale › **Synthèse vocale** : télécharge la voix anglaise (États-Unis).
   - Pour une reconnaissance vocale hors ligne, installe le pack anglais : Google › Reconnaissance vocale hors connexion.

## Choix et limites

- **Accent** : américain par défaut. Pour l'anglais britannique, remplace `AppConfig.ACCENT` par `Locale.UK`.
- **Score oral** : le moteur de reconnaissance « corrige » vers des mots plausibles. Le score mesure surtout si on te comprend, pas la finesse de l'accent.
- **Sauvegarde** : la sauvegarde automatique d'Android (`allowBackup`) inclut la base de progression. Un export JSON est prévu.
