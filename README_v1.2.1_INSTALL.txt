================================================================================
McQueen's mod [Fakepixel] v1.2.1 — Patch Installation Guide
================================================================================

1. UPLOAD THESE 27 FILES TO YOUR GITHUB REPO (preserving exact folder paths):
   - src/main/java/io/github/moulberry/notenoughupdates/NotEnoughUpdates.java
   - src/main/java/io/github/moulberry/notenoughupdates/mixins/MixinGuiUtils.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/NEUConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/About.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenAlertsConfig.java         [NEW]
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenAssistantConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenCommandsConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenCustomizerConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenGardenConfig.java         [NEW]
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenGemstoneRoutesConfig.java [NEW]
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenHollowsConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenHudConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenNavigationConfig.java     [NEW]
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenQolConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/options/separatesections/McQueenRoutesConfig.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenAssistant.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenCrystalTracker.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenExtrasUtil.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenGardenUtil.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenGemstoneRoute.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenHudEditorGui.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenManager.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenPathfinder.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenQolUtil.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenRenderer.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenRoutes.java
   - src/main/java/io/github/moulberry/notenoughupdates/mcqueen/McQueenWaypointListGui.java

2. DELETE THESE 10 OUTDATED STRAY ROOT .java FILES FROM YOUR REPO ROOT FOLDER:
   (Gradle ignores root files and only compiles src/main/java/...)
   - McQueenAssistant.java
   - McQueenAssistantGui.java
   - McQueenCrystalTracker.java
   - McQueenExtrasUtil.java
   - McQueenHudEditorGui.java
   - McQueenManager.java
   - McQueenPathfinder.java
   - McQueenQolUtil.java
   - McQueenRenderer.java
   - McQueenRngGui.java

3. TAG RELEASE AS v1.2.1 ON GITHUB:
   Because buildSrc/versioning.kt reads the mod JAR version from git tags,
   create/push tag "v1.2.1" so GitHub Actions outputs the v1.2.1 JAR cleanly.

4. ZERO-DATA-LOSS MIGRATION:
   Your saved Gemini API key, Companion Name, HUD positions, and routes
   automatically migrate from v1.2.0 to v1.2.1 on first launch!
