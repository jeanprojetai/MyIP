<p align="center"><img src="docs/icon.svg" width="96" alt="MyIP : globe et repère" /></p>
<h1 align="center">MyIP</h1>
<p align="center">IP publique et géolocalisation IP · Android natif</p>

<p align="center"><img src="docs/preview-dark.png" width="240" alt="Thème sombre" /> <img src="docs/preview-light.png" width="240" alt="Thème clair" /> <img src="docs/preview-history.png" width="240" alt="Historique compact de 1 000 entrées" /></p>
<p align="center"><em>Données de démonstration fictives.</em></p>

[Sélecteur de couleur](docs/preview-picker.png) · [Thème personnalisé](docs/preview-custom.png) · [Thème Nuit noir et rouge](docs/preview-night.png) · [Réseau actif](docs/preview-local-network.png)

[Réglages FR](docs/preview-settings-fr.png) · [Settings EN](docs/preview-settings-en.png) · [History EN](docs/preview-history-en.png)

## Fonctionnalités

**[Télécharger MyIP 1.4.5 (APK signé)](https://github.com/jeanprojetai/MyIP/releases/tag/v1.4.5)** · Android 8.0+

- Test manuel de l’adresse IP publique utilisée pour joindre le service (IPv4 ou IPv6).
- Ville, région, pays, opérateur, ASN et fuseau lorsque disponibles.
- Localisation **approximative de l’IP**, sans GPS ; ouverture dans une application de carte.
- Copie de l’IP et partage de la mesure.
- Type de connexion et VPN déclaré par Android, sans garantie sur le routage de tout le trafic.
- Réseau actif : adresses locales IPv4/IPv6, interface et passerelles par défaut lorsqu’elles sont fournies par Android. Copie individuelle, lecture locale sans test Internet ni permission supplémentaire. Un VPN affiche les adresses de son tunnel ; une passerelle absente n’est pas remplacée par une valeur supposée.
- Historique : entrées VPN dans la couleur d’accent des boutons de navigation, y compris avec un thème personnalisé ; libellé VPN conservé.
- Réglages : choix français/anglais par drapeau 🇫🇷/🇬🇧, enregistré pour les prochains lancements, et réglage de l’apparence. Interface, dialogues, erreurs, noms des pays et partage traduits via les ressources Android.
- Historique privé limité à 1 000 entrées : lignes compactes numérotées de la plus récente (1) à la plus ancienne, recherche IP/ville/opérateur conservant les numéros de la liste complète, défilement rapide, suppression individuelle ou complète, enregistrement désactivable. La numérotation suit le classement et se recalcule après ajout ou suppression.
- Cinq thèmes : clair, sombre, OLED noir pur, nuit (fond noir pur, textes et contours rouges, logo et dialogues assortis) et accent personnalisé avec palette tactile, aperçu, curseurs de teinte/saturation/luminosité, saisie hexadécimale. Toutes les couleurs sont acceptées.
- Recherche hors du fil d’interface, service de secours, gestion des erreurs, du mode hors ligne et des changements de réseau. Délai total maximal de 20 secondes ; conservation du test en cours lors d’une rotation.
- Icône adaptative vectorielle en relief : repère bleu #404CFF biseauté, globe en creux, reflets et ombre portée. Variante monochrome dédiée aux icônes thématiques Android ; logo rouge sobre conservé dans Nuit.
- Notifications réseau limitées au statut, sans reconstruction de l’écran ni retour en haut de page. Défilement conservé lors des mises à jour de résultat. Informations de confidentialité accessibles dans Réglages → À propos.

## Confidentialité et limites

Aucun test au lancement, aucune permission de localisation, aucun compte, publicité ou outil de suivi intégré. Les seules permissions sont `INTERNET` et `ACCESS_NETWORK_STATE`.

Un appui sur Tester contacte [ipwho.is](https://ipwhois.io/documentation) en HTTPS. En cas d’échec : [ipapi.co](https://ipapi.co/api/), puis [ipify](https://www.ipify.org/) pour l’IP seule. Ces fournisseurs voient l’IP publique et appliquent leurs propres politiques et quotas. Les services gratuits ne garantissent pas leur disponibilité. La géolocalisation peut être incomplète, inexacte ou correspondre à la sortie d’un VPN. Les coordonnées absentes ne sont jamais remplacées par (0, 0).

Les mesures sont stockées dans les préférences privées de l’app ; sauvegardes cloud et transferts Android exclus. Désinstaller l’app efface ses données. Partager et Carte transmettent les informations à l’application choisie. Le temps de recherche affiché inclut les éventuels services de secours : ce n’est pas un ping. Une recherche retourne l’IP de la connexion au fournisseur, pas l’ensemble des adresses de l’appareil.

Le bloc « Réseau actif » est actualisé indépendamment de la dernière mesure publique. Les adresses locales et passerelles ne sont ni enregistrées dans l’historique ni ajoutées au texte de partage de l’IP publique. Elles se copient individuellement. Les routes directement connectées, les routes sans prochain saut et les routes d’une autre interface ne sont pas présentées comme des passerelles. Les adresses IPv6 de lien local conservent leur portée d’interface.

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

APK de développement : `artifacts/MyIP-debug.apk` après le script PowerShell, ou `app/build/outputs/apk/debug/app-debug.apk` avec Gradle. Identifiant `fr.jeanprojetai.myip.debug`, séparé de l’app principale pour préserver ses données pendant les tests. Aucune clé privée n’est incluse dans le dépôt.

Pour générer un APK release signé : `./tools/package-release.ps1`. Le script réutilise ou crée une clé locale et son mot de passe dans `artifacts/signing/` (exclus de Git), puis signe et vérifie `artifacts/MyIP-<version>.apk`. Conserver ce dossier pour signer les futures mises à jour. La release remplace la précédente sans désinstallation ; le debug s’installe à côté.

## Tests sur appareil

Activer le débogage USB, autoriser l’ordinateur, puis :

```powershell
.\tools\test-device.ps1 -Serial '<numéro renvoyé par adb devices>'
```

L’instrumentation sans dépendance vérifie les réponses IPv4/IPv6, les données invalides ou absentes, les services de secours, le mode hors ligne, les changements de réseau, le délai maximal, les applications externes absentes, l’historique de 1 000 entrées avec recherche et recyclage, les suppressions, les cinq thèmes et la conservation du défilement après 50 notifications réseau. Les captures de démonstration utilisent l’IP de documentation `203.0.113.8`, jamais une IP réelle.

## Structure

- `MainActivity` : interface native et thèmes.
- `LookupSession` : recherche asynchrone conservée lors des rotations, délai et contrôle du réseau.
- `IpRepository` : transport HTTPS borné et services de secours.
- `IpResult` : validation, normalisation, sérialisation.
- `HistoryStore` : historique local borné et récupération des entrées valides.
- `LocalNetworkInfo` : adresses et passerelles du réseau actif, filtrage des routes, distinction VPN et absence de données.
- `AppLanguage` et `res/values[-en]/strings.xml` : préférence de langue, traductions et affichage des anciens libellés réseau.

## Licence

[MIT](LICENSE).
