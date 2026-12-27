# Politique de Confidentialité — GlossMark

**Date d’entrée en vigueur :** 27 décembre 2026  
**Développeur / Responsable du traitement :** Northfield Software LTD (Maani Singh)  
**Adresse :** 89 Queens Head Road, Birmingham, Royaume-Uni  
**Contact Support & Confidentialité :** `maanindersinghsidhu@gmail.com` | `+447821354276`  
**URL de la politique hébergée :** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#gloss-mark

## 1. Architecture atelier d’abord en local
GlossMark est conçu pour fonctionner 100% hors-ligne dans les baies de detailing et les vans mobiles. Les inspections de véhicules, les lectures de micromètre à 16 zones, les épingles de défauts, les taux horaires d’atelier, les marges SKU de traitement céramique et les traits de signature client sont stockés localement sur votre appareil dans une base de données SQLite chiffrée privée (Room) et des préférences Jetpack DataStore. Nous ne nécessitons aucune inscription de compte, n’intégrons aucun SDK publicitaire et n’effectuons aucun suivi comportemental.

## 2. Synchronisation cloud et authentification optionnelles
Si vous choisissez volontairement de vous connecter via Google Credential Manager sur l’écran des paramètres du studio :
- L’authentification est traitée via Google Identity Services et Firebase Authentication isolé par tenant (`gloss-mark-83way`).
- Les inspections de votre atelier et vos réglages de tarifs studio sont synchronisés strictement sous votre espace de nom utilisateur authentifié (`/users/{uid}/...`) dans notre base de données Cloud Firestore (`gloss-mark`), protégée par des règles de sécurité Firestore strictes.
- Vous pouvez vous déconnecter à tout moment ou arrêter la synchronisation immédiatement tout en conservant l’intégralité de la fonctionnalité locale hors-ligne.

## 3. Photos, caméra et analyse de défauts par IA
- **Torche anti-hologramme CameraX :** L’autorisation de la caméra est demandée uniquement si vous ouvrez la caméra d’inspection optionnelle avec torche pour capturer une photo dans le stockage cache privé de l’application (`FileProvider`).
- **Sélecteur de photos système :** Lors de la sélection de photos d’inspection existantes, GlossMark utilise le sélecteur de photos Android respectueux de la vie privée (`PickMultipleVisualMedia`) et ne demande jamais de permissions globales de stockage de la galerie (`READ_MEDIA_IMAGES`).
- **Analyseur de défauts Gemini 2.5 Flash :** Seules les 4 photos de panneaux maximum que vous soumettez explicitement en appuyant sur **Analyser le panneau et estimer l’étape** sont transmises de manière sécurisée à Firebase AI Logic (`gemini-2.5-flash`) pour générer des étiquettes de défauts JSON structurées, des estimations d’étapes et des notes de soins clients. Hors-ligne, GlossMark utilise son estimateur déterministe intégré.

## 4. Paiements et facturation Google Play
Les abonnements Pro optionnels (`glossmark_pro_monthly`, `glossmark_pro_yearly`) et les déverrouillages à vie (`glossmark_pro_lifetime`) sont traités exclusivement par Google Play Billing Library v8. Northfield Software LTD ne reçoit ni ne stocke jamais les détails de votre carte bancaire ou de votre instrument de paiement.

## 5. Exportations et contrôle des données
Les rapports d’inspection CSV, les devis textuels, les sauvegardes JSON et les certificats PDF personnalisés sont générés localement sur votre appareil et partagés uniquement lorsque vous lancez la feuille de partage du système Android ou le Framework d’accès au stockage (`CreateDocument`). Les exportations CSV appliquent un échappement contre l’injection de formules RFC-4180 (`=`, `+`, `-`, `@`) pour protéger les tableurs.

## 6. Confidentialité des enfants et contact
GlossMark est un outil commercial B2B de detailing automobile non destiné aux enfants de moins de 13 ans. Pour toute demande de suppression de données ou question de confidentialité, envoyez un e-mail à `maanindersinghsidhu@gmail.com`.
