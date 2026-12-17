# Crabby 🦀 — Mobile Roblox Development Environment

**Crabby** is a native Android mobile Roblox development environment built from scratch in **Kotlin + Jetpack Compose + Material 3**, featuring an original glossy purple 3D crab mascot (**Crabby**), a working interactive 3D viewport, a mobile-first Luau script editor, real `.rbxlx`/`.rbxmx` XML import & export, official Roblox OAuth 2.0 PKCE / Quick Sign-In, an integrated **Crabby AI** assistant, a curated Marketplace, and an interactive Learning Center.

---

## Key Features

### 1. Mobile 3D Studio & Project Manager
- **Project Management**: Create experiences from templates (`Baseplate`, `Obby Starter`, `Tycoon Base`, `Arena Kit`), rename, duplicate, delete, and persist locally as JSON.
- **Interactive 3D Viewport**: Perspective 3D camera (orbit, zoom, reset), tap-to-select 3D ray picking, `Move` / `Rotate` / `Scale` tools with `X`/`Y`/`Z`/`Free` axis locks and stud grid snapping, Object Explorer, and Properties Inspector (Name, Color, Material, Anchored, CanCollide, Transparency).
- **Terrain Sculpting**: Raise hills, flatten, and paint materials (`Grass`, `Rock`, `Sand`, `Water`, `Snow`, `Basalt`) directly in the 3D scene.
- **Native Roblox XML Compatibility**: Export complete `.rbxlx` place files (Workspace Parts/Models/Folders + Terrain + Server/Client/Module Scripts) that open directly in **Roblox Studio Desktop**, and import `.rbxlx`/`.rbxmx` files via Android Document Picker.

### 2. Mobile Luau Script Editor
- Multi-tab script workspace (`Script`, `LocalScript`, `ModuleScript`).
- Real-time Luau syntax highlighting, synced line numbers, auto-indentation, live autocomplete bar, static Luau error/warning linter, Find & Replace, Undo/Redo, Copy/Paste, mobile symbol accessory bar, and 1-tap **Ask Crabby AI**.

### 3. Official Roblox Account Authentication
- **Roblox OAuth 2.0 + PKCE** (`apis.roblox.com/oauth/v1/authorize`, redirect URI `crabby://auth/callback`) via Chrome Custom Tabs.
- **Roblox Cross-Device Quick Sign-In Code** (`apis.roblox.com/auth-token-service/v1/login/create`).
- **Local Offline Studio Mode** for instant building. Crabby **never** asks for Roblox passwords.

### 4. Crabby AI, Marketplace & Learning Center
- **Crabby AI**: Works out-of-the-box with a built-in Luau Assistant Engine and optionally connects to your own **Gemini** or **OpenAI** API key in Settings. Includes Copy Code, 1-tap **Insert into Studio**, Regenerate, and persistent chat history.
- **Marketplace**: Search and filter verified 3D prefabs, Luau scripts, and UI templates — every asset genuinely inserts its Parts or Scripts into your active Studio project.
- **Learning Center**: Interactive Luau, 3D CFrame, UI TweenService, and RemoteEvent lessons with progress tracking, starter code launcher, and quizzes.

---

## Native Capabilities vs. Roblox Studio Desktop

| Capability | Crabby (Native Mobile) | Requires Roblox Studio Desktop |
| --- | :---: | :---: |
| 3D Scene Building, Parts, Models, Folders & Terrain | Yes | — |
| Luau Editing, Syntax Highlighting, Autocomplete & Linting | Yes | — |
| `.rbxlx` / `.rbxmx` Place File Import & Export | Yes | — |
| Roblox OAuth 2.0 PKCE & Quick Sign-In Code | Yes | — |
| Live Roblox Physics / Server Playtest Engine | — | Yes |
| Direct Cloud Publishing (without Open Cloud API key) | — | Yes |

---

## Building the APK

1. To enable automated GitHub Actions APK builds, copy `ci/build-apk.yml` to `.github/workflows/build.yml` in GitHub.
2. Or build locally with Android Studio / Gradle 8.9 + JDK 17:
   ```bash
   gradle assembleDebug
   ```
