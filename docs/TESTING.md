# Validation sur appareil

## Version 1.4.5 — 5 décembre 2026

Vérification ciblée de l’APK signé sur le S23 Ultra : « Version 1.4.5 » visible en bas de Settings et titre « MyIP 1.4.5 » dans About, cohérents avec versionName du paquet installé. Ressource app_version générée automatiquement depuis versionName. Android Lint, compilation release et vérification de signature réussis ; installation en mise à jour conservant les données.

## Version 1.4.4 — 5 décembre 2026

Nouvelle icône vectorielle avec dégradés natifs Android, globe en creux, biseau, reflets et ombres ; fond adaptatif en dégradé et masque monochrome distinct. Logo normal rendu depuis le même drawable ; dessin Nuit conservé. SVG documentaire exporté depuis le vectoriel Android avec tools/export-icon-svg.py. Aperçu natif de l’icône adaptative exporté sur le S23 Ultra pour inspection visuelle.

105 contrôles de régression réussis sur le S23 Ultra, dont le maintien du rendu noir et rouge dans Nuit. Compilation et Android Lint réussis. Marges ajustées après inspection du masque adaptatif pour garder le point satellite entier.

## Version 1.4.3 — 5 décembre 2026

105 contrôles réussis sur le S23 Ultra. Vérification des pixels des vues IP, Réglages, Historique et dialogue du thème Nuit : aucun pixel avec composante verte ou bleue supérieure à 2 et plus de 85 % de noir pur. Boutons sélectionnés à contour rouge sur noir, logo rouge, switch rouge, dialogues noirs et rouges ; libellés de langue sans emoji multicolore dans Nuit. Retour au thème sombre : accent de l’app et attribut natif colorAccent restaurés. Suite existante de régression réussie ; compilation et Android Lint réussis. Captures de démonstration du thème Nuit disponibles dans docs/preview-night*.png.

## Version 1.4.2 — 5 décembre 2026

Bug reproduit sur le S23 Ultra avant correction : « Appliquer » laisse le sélecteur ouvert et ne sauvegarde pas le bleu saturé #0000FF. Le contrôle de contraste rejetait cette couleur, avec un message potentiellement hors écran. Suppression de ce refus dans la palette et dans la saisie hexadécimale ; gestion d’une seule boîte de dialogue et écouteur attaché directement au bouton affiché.

100 contrôles réussis après correction : applications répétées de noir, gris sombre, #404CFF, blanc et bleu saturé ; valeur exacte sauvegardée et champ synchronisé ; annulation ; saisie invalide ; fond VPN contrasté pour les couleurs sombres et remise à zéro lors du recyclage des lignes ordinaires. Suite existante réseau, historique, langues et défilement réussie. Compilation et Android Lint réussis. Icône et accent par défaut #404CFF.

## Version 1.4.1 — 5 décembre 2026

Icône vectorielle, logo et accent par défaut centralisés sur #40FF00. Compilation, Android Lint, signature APK et 84 contrôles sur le S23 Ultra réussis. Rendu du logo et de l’accent inspecté sur les captures. Release 1.4.1 installée sans désinstallation ; apps de validation retirées.

## Version 1.4.0 — 5 décembre 2026

84 contrôles réussis sur le S23 Ultra. Cas ajoutés : drapeaux de sélection provoquant le changement effectif de langue, restauration de la page Réglages, interface et palette anglaises, traductions des anciens réseaux français, pluriels anglais, noms des pays et partage, erreurs réseau anglaises, préférence conservée après un nouveau lancement d’Activity, retour au français, conservation des données et de l’accent. Couleur VPN strictement identique à l’accent dans les cinq thèmes et après choix d’une couleur personnalisée. Captures FR/EN inspectées visuellement. Android Lint : aucune erreur bloquante.

Release 1.4.0 installée en mise à jour sans désinstallation. Passage en anglais puis retour au français vérifiés sur la release via les drapeaux, avec conservation de la couleur personnalisée. Les apps de validation ont été retirées.

## Version 1.3.0 — 5 décembre 2026

66 contrôles réussis sur le S23 Ultra. Ajouts vérifiés : adresses IPv4/IPv6 locales triées et dédupliquées, exclusion des adresses non attribuées/boucle locale/multicast, portée d’interface des IPv6 de lien local, seules passerelles unicast par défaut de l’interface active retenues, absence de passerelle sur un tunnel direct, cas hors ligne et IPv6 seul. Vérifications UI : adresses visibles sans lancer de recherche publique, effacement des anciennes adresses à la déconnexion, actualisation sans retour en haut, contraste VPN dans les cinq thèmes, couleur et libellé VPN conservés au stockage, styles correctement réinitialisés lors du recyclage des lignes. Captures de démonstration inspectées visuellement, sans aucune adresse réelle du téléphone. Android Lint : aucune erreur bloquante.

Release 1.3.0 installée en mise à jour sans désinstallation. Sur le réseau Wi-Fi réel du téléphone, l’IPv4 et la passerelle affichées ont été comparées à `ip addr` et aux routes Android : correspondance confirmée pour les deux. Les valeurs réelles restent exclues du dépôt. Les apps de validation ont été retirées.

## Version 1.2.1

Numérotation sans préfixe vérifiée sur les lignes initiales, recyclées et filtrées. Compilation, Android Lint et 47 contrôles sur le S23 Ultra réussis. Release 1.2.1 installée en mise à jour sans désinstallation ; apps de validation retirées.

## Version 1.2.0

47 contrôles réussis sur le S23 Ultra : suite précédente, numérotation initiale et actualisation des numéros des lignes recyclées, numérotation conservée après recherche, ouverture de la palette, sélection par curseurs et par toucher, limites de la palette, refus d’une couleur au contraste insuffisant, annulation sans modification, application enregistrée et synchronisation du champ hexadécimal. Captures de la palette et de l’historique numéroté inspectées visuellement.

Release 1.2.0 installée sans désinstallation, puis version et ouverture du sélecteur vérifiées sur l’app principale. Le sélecteur reprend la couleur existante ; annulation sans modification. Les deux apps de validation ont été retirées.

## Version 1.1.1

Compilation, Android Lint et 37 contrôles sur le S23 Ultra réussis. Captures inspectées : switch « Enregistrer » adjacent au libellé et séparé d’« Effacer », bouton « Tester » agrandi et en gras. Mise à jour release 1.1.1 installée sans désinstallation. Confirmation « 4 entrées » vérifiée sur l’historique existant puis annulée, sans suppression de données.

## Version 1.1.0

37 contrôles réussis sur le S23 Ultra : régressions IPv4/IPv6, sources de secours, erreur hors ligne sans requête réseau, rejet d’une réponse après changement de réseau, expiration du délai avec conservation de la dernière mesure, absence de carte avec repli navigateur, absence simultanée des deux, absence/blocage du partage, historique de 1 000 entrées (seules les lignes visibles sont créées), recherche et résultat vide, cinq thèmes, conservation de l’arbre de vues et du défilement après 50 notifications réseau puis conservation du défilement après reconstruction du résultat.

Les scénarios d’erreur réseau et d’applications absentes utilisent des doubles contrôlés, sans déconnecter le téléphone ni désactiver ses applications. Les tests s’exécutent dans `fr.jeanprojetai.myip.debug`, séparé de l’installation principale.

Release 1.1.0 installée via `adb install -r` avec la clé existante, sans désinstallation. Lancement et erreur « Aucun réseau disponible » vérifiés sur la release, le téléphone étant hors ligne lors de cet essai. Captures des thèmes clair/sombre et de l’historique de 1 000 lignes inspectées visuellement. Android Lint : aucune erreur bloquante.

## Version 1.0.0

Appareil physique : Samsung Galaxy S23 Ultra (SM-S918B), Android 17. Version MyIP 1.0.0.

- Compilation debug, APK de tests, release R8 et Android Lint : réussis, aucune erreur bloquante.
- Instrumentation sur le téléphone : **20 vérifications réussies**. Validation IPv4 et IPv6 (compressée et IPv4 mappée), erreurs fournisseur et données invalides, absence de coordonnées, services de secours, panne totale, historique limité à 100, suppression individuelle/complète, récupération d’une entrée corrompue, rendu des cinq thèmes et des écrans principaux.
- Captures claire/sombre inspectées visuellement. Les captures du dépôt contiennent exclusivement des données fictives de documentation.
- Release optimisée signée avec une clé propre au projet ; signature APK v2/v3 vérifiée avec `apksigner`. Clé et mot de passe conservés localement, exclus de Git.
- Release installée et lancée sur le téléphone ; recherche réelle en Wi-Fi réussie avec IP, ville, pays, coordonnées et opérateur fournis par ipwho.is.
- Rotation portrait/paysage puis retour : la mesure affichée est conservée.
- Copie de l’IP et ouverture du sélecteur de partage vérifiées ; aucun message envoyé.
- Historique : la mesure réelle apparaît ; le dialogue de suppression complète fonctionne.
- Le bouton Carte ouvre le sélecteur Android puis Google Maps avec les coordonnées et le libellé « Emplacement approximatif de l’IP ».
- Aucun plantage MyIP observé pendant les essais.

La panne des fournisseurs est simulée par le transport injectable dans les tests. Tous les opérateurs, VPN, appareils et versions Android ne sont pas couverts par ces essais. L’IP et la position réelles du téléphone ne sont pas publiées.
