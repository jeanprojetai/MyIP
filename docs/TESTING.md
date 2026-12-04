# Validation du 4 décembre 2026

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
