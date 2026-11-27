# ISETCare — application Android (Kotlin + Java)

Gestion intelligente du matériel et des réclamations techniques de l'ISET Radès.
Projet d'intégration L3 DSI - DidouSoft.

## Ouvrir le projet

1. Décompresser le zip.
2. Android Studio : **File > Open** et choisir le dossier `ISETCare`.
3. Attendre la fin du *Gradle Sync* (connexion Internet nécessaire la première fois).
4. Lancer sur un émulateur ou un téléphone (Android 8.0 / API 26 minimum).

Si Android Studio propose de mettre à jour le plugin Gradle (AGP), vous pouvez accepter.

## Serveur (obligatoire)

L'application lit et écrit ses données dans **PostgreSQL** via le backend Spring Boot du site web
(le même que le site React). Démarrez d'abord le backend (`D:\ISETCare-web\start.bat`).

- Émulateur : adresse par défaut `http://10.0.2.2:8081/`.
- Téléphone réel : sur l'écran de connexion, « Paramètres du serveur » → adresse IP du PC
  sur le même Wi-Fi (ex. `http://192.168.1.20:8081/`). Autorisez Java dans le pare-feu Windows.

Les mots de passe ne sont **jamais** stockés ni affichés sur le téléphone : ils sont vérifiés
par le serveur (BCrypt) qui renvoie un token JWT.

## Comptes de démonstration (créés par le site au premier démarrage)

Les mêmes comptes servent sur le site web et sur l'application :

| Rôle | E-mail |
|---|---|
| Déclarant (enseignante) | enseignant@isetcare.tn |
| Technicien | technicien@isetcare.tn |
| Administrateur | admin@isetcare.tn |

Les mots de passe sont dans le README du site (ils ne sont jamais affichés dans l'application).

## IA (pop-up de suggestion)

En signalant une panne, une pop-up propose une **catégorie** et une **priorité** :
« Accepter et envoyer » ou « Modifier ». L'analyse est faite par le serveur
(`POST /api/ia/analyser`) avec **Gemini** si une clé est configurée (fichier
`D:\ISETCare-web\gemini-key.txt`), sinon par mots-clés. Sans connexion, le téléphone
utilise son propre classifieur (`ai/IncidentClassifier.java`).

## Scénario de démonstration (application + site)

1. **Déclarant** (téléphone) : Scanner > saisir `PC-005` > Signaler une panne > la pop-up IA
   propose la catégorie et la priorité > Accepter et envoyer.
2. **Administrateur** (site web) : la réclamation apparaît aussitôt dans « Réclamations » >
   Affecter un technicien.
3. **Technicien** (téléphone) : Suivi > ouvrir la mission > Saisir mon intervention > Résolu.
4. **Déclarant** : la cloche affiche les notifications, la réclamation est « Résolu » ;
   le site affiche la même chose.

## Écrans (maquettes Figma M01 à M08)

| Maquette | Fichier |
|---|---|
| M01 Connexion | `ui/LoginActivity.kt` |
| M02 Scanner un QR Code | `ui/ScanFragment.kt` |
| M03 Fiche équipement | `ui/EquipementActivity.kt` |
| M04 Signaler une panne | `ui/SignalerActivity.kt` |
| M05 Ma réclamation | `ui/ReclamationActivity.kt`, `ui/SuiviFragment.kt` |
| M06 Notifications | `ui/NotificationsActivity.kt` |
| M07 Mon intervention | `ui/InterventionActivity.kt` |
| M08 Mon agenda | `ui/AgendaFragment.kt` |

## Organisation du code

- **Kotlin** (`ui/`) : activités, fragments, listes.
- **Java** (`model/`, `data/`, `ai/`, `network/`) : classes métier du diagramme de classes,
  règles métier, IA et contrat de l'API.
- `data/DataStore.java` : données et règles métier. Les données sont stockées sur le
  téléphone, l'application fonctionne donc sans serveur.
- `ai/IncidentClassifier.java` : catégorie + priorité à partir de la description (mots-clés).
- `ai/ReplacementAdvisor.java` : recommandation Réparer / Surveiller / Remplacer.
- `network/IsetCareApi.java` : endpoints de l'API REST Spring Boot (Retrofit).

## Architecture des données

- `data/DataStore.java` : appels à l'API + copie locale (affichage instantané et hors ligne).
- `network/IsetCareApi.java` : endpoints `/api/auth/login`, `/api/mobile/**`, `/api/ia/analyser`.
- `network/ApiClient.java` : Retrofit + token JWT.
