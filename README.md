<p align="center"><img src="docs/icon.svg" width="96" alt="MyIP : globe et repère" /></p>
<h1 align="center">MyIP</h1>
<p align="center">Votre connexion, en un regard.<br>Une petite app Android native, en français, sans publicité ni compte.</p>

<p align="center"><img src="docs/preview-dark.png" width="270" alt="Thème sombre" /> <img src="docs/preview-light.png" width="270" alt="Thème clair" /></p>
<p align="center"><em>Données de démonstration fictives.</em></p>

## Fonctionnalités

**[Télécharger MyIP 1.0.0 (APK signé)](https://github.com/jeanprojetai/MyIP/releases/tag/v1.0.0)** · Android 8.0+ · environ 34 Ko

- Test manuel de l’adresse IP publique utilisée pour joindre le service (IPv4 ou IPv6).
- Ville, région, pays, opérateur, ASN et fuseau lorsque disponibles.
- Localisation **approximative de l’IP**, sans GPS ; ouverture dans une application de carte.
- Copie de l’IP et partage de la mesure.
- Type de connexion et VPN déclaré par Android, sans garantie sur le routage de tout le trafic.
- Historique privé limité à 100 mesures, suppression individuelle ou complète, enregistrement désactivable.
- Cinq thèmes : clair, sombre, OLED noir pur, nuit et accent personnalisé avec validation du contraste.
- Recherche hors du fil d’interface, service de secours, gestion des erreurs, du mode hors ligne et des changements de réseau. Délai total maximal de 20 secondes ; conservation du test en cours lors d’une rotation.
- Icône adaptative vectorielle, variante monochrome pour les icônes thématiques Android.

## Confidentialité et limites

Aucun test au lancement, aucune permission de localisation, aucun compte, publicité ou outil de suivi intégré. Les seules permissions sont `INTERNET` et `ACCESS_NETWORK_STATE`.

Un appui sur Tester contacte [ipwho.is](https://ipwhois.io/documentation) en HTTPS. En cas d’échec : [ipapi.co](https://ipapi.co/api/), puis [ipify](https://www.ipify.org/) pour l’IP seule. Ces fournisseurs voient l’IP publique et appliquent leurs propres politiques et quotas. Les services gratuits ne garantissent pas leur disponibilité. La géolocalisation peut être incomplète, inexacte ou correspondre à la sortie d’un VPN. Les coordonnées absentes ne sont jamais remplacées par (0, 0).

Les mesures sont stockées dans les préférences privées de l’app ; sauvegardes cloud et transferts Android exclus. Désinstaller l’app efface ses données. Partager et Carte transmettent les informations à l’application choisie. Le temps de recherche affiché inclut les éventuels services de secours : ce n’est pas un ping. Une recherche retourne l’IP de la connexion au fournisseur, pas l’ensemble des adresses de l’appareil.

## Compiler

Android 8.0+ (API 26), SDK 35, JDK 17+ (JDK 21 testé), Gradle 8.11.1 et Android Gradle Plugin 8.9.1. Aucune bibliothèque d’exécution tierce.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\openjdk\jdk-21.0.8'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\tools\build.ps1
```

Ou, sur un environnement Android configuré :

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug
```

APK installable de développement : `artifacts/MyIP-1.0.0.apk` après le script PowerShell, ou `app/build/outputs/apk/debug/app-debug.apk` directement avec Gradle. La variante release est optimisée avec R8 ; elle doit être signée avec votre clé avant distribution. Aucune clé privée n’est incluse dans le dépôt.

Pour générer un APK release signé : `./tools/package-release.ps1`. Le script crée une clé locale et son mot de passe dans `artifacts/signing/` (exclus de Git), puis signe et vérifie `artifacts/MyIP-1.0.0.apk`. Conserver ce dossier en lieu sûr pour signer les futures mises à jour. Une version debug utilise une autre signature et doit être désinstallée avant de passer à la release.

## Tests sur appareil

Activer le débogage USB, autoriser l’ordinateur, puis :

```powershell
.\tools\test-device.ps1 -Serial '<numéro renvoyé par adb devices>'
```

L’instrumentation sans dépendance vérifie les réponses IPv4/IPv6, les données invalides ou absentes, les deux services de secours, la panne totale, la limite de l’historique, les suppressions, la récupération d’une entrée corrompue et les cinq thèmes. Les données fictives restent séparées de l’historique utilisateur. Les captures de démonstration utilisent l’IP de documentation `203.0.113.8`, jamais une IP réelle.

## Structure

- `MainActivity` : interface native et thèmes.
- `LookupSession` : recherche asynchrone conservée lors des rotations, délai et contrôle du réseau.
- `IpRepository` : transport HTTPS borné et services de secours.
- `IpResult` : validation, normalisation, sérialisation.
- `HistoryStore` : historique local borné et récupération des entrées valides.

## Licence

[MIT](LICENSE).
