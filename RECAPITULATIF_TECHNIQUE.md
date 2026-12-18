# LinkGuard — Récapitulatif technique

Java · minSdk 24 · compileSdk 34 · SQLite natif · Retrofit 2.9 + Gson · Material Components.

## Architecture (`com.linkguard.app`)
- `activities/` MainActivity (saisie, analyse), ResultActivity (score, constats, RDAP, URLhaus),
  HistoryActivity (liste, ouverture, suppression unitaire / totale), SettingsActivity (clé URLhaus).
- `analysis/` UrlAnalyzer (validation + règles locales), RiskScorer (score 0-100, niveau),
  AnalysisManager (orchestration, thread d'arrière-plan).
- `api/` ApiClient (OkHttp/Retrofit), RdapService (GET rdap.org/domain/{d}),
  UrlhausService (POST urlhaus-api.abuse.ch/v1/url/ avec Auth-Key).
- `model/` AnalysisResult, Finding, RiskLevel, RdapResponse, UrlhausResponse, HistoryItem.
- `database/` DatabaseHelper (SQLiteOpenHelper), HistoryRepository (requêtes paramétrées).
- `util/` AppExecutors, Prefs, RiskUi, DomainUtils.

## Fonctionnalités
Analyse locale (HTTP/HTTPS, IP comme domaine y compris IPv6 et IP décimale/hexa, `@`, IDN/punycode,
sous-domaines, tirets, chiffres, extensions de domaine abusées, raccourcisseurs, port non standard,
longueur, mots-clés sensibles, marque dans un domaine tiers, exécutables, encodage %) ·
RDAP (registrar, dates, âge, statuts) · URLhaus (statut, menace, tags, référence) ·
score /100 borné · 4 niveaux (0-24 faible, 25-49 modéré, 50-74 élevé, 75-100 critique) ·
historique SQLite · navigation entre 4 écrans · palette demandée, cartes arrondies, icônes vectorielles.

## Score
Somme des points des constats, bornée à [0,100]. Domaine > 5 ans : −10. URL listée URLhaus : +100 (en ligne)
ou +70, avec plancher à 75. Seuils et poids : `RiskLevel.java`, `UrlAnalyzer.java`, `AnalysisManager.java`.

## Limitations
- Le cahier des charges initial n'était pas joint : poids, seuils et textes sont mes choix, faciles à ajuster.
- Pas de Public Suffix List embarquée : le domaine enregistrable est approximé (liste réduite de suffixes à 2 niveaux).
- RDAP via rdap.org : certaines extensions n'ont pas de RDAP (réponse 404 traitée sans pénalité).
- URLhaus : recherche de l'URL exacte uniquement ; absence de résultat ≠ lien sûr.
- Clé URLhaus en SharedPreferences privées (non chiffrées) ; backup Android désactivé.
- Les usages commerciaux de l'API URLhaus peuvent exiger un abonnement (conditions abuse.ch).
- Pas de `gradlew` / `gradle-wrapper.jar` : Android Studio gère Gradle via `gradle-wrapper.properties`.
