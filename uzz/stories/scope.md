# Project Name: Uzzo Workflow for Netbeans
**Version:** 0.0.0-SNAPSHOT

## Overall Description

A NetBeans module that integrates the Uzzo knowledge base into the IDE for NetBeans projects. Whenever a project contains a top-level `uzz` directory, it surfaces that directory in the Projects tree, decorates the knowledge base sections, and redirects documents opened from the knowledge base into a dedicated editor deck.

Functional domains:
- **Knowledge Base Node**: surface the project's `uzz` folder in the NetBeans logical view and keep it in sync with the file system.
- **Section Presentation**: give the `library`, `project`, `skills`, and `stories` folders their dedicated icons while keeping normal folder behaviour.
- **Dedicated Editor Deck**: dock documents opened from inside `uzz` into a separate editor deck on the right of the IDE.
- **Knowledge Base Initialization**: create or complete the `uzz` knowledge base of an existing Maven project from the IDE, programmatically (no LLM), equivalent to the `uzzo-init` skill and using the content shipped by the `uzzo-workflow` dependency.
- **Knowledge Base Upgrade**: upgrade an existing `uzz` knowledge base to the version bundled with the module. The installed version is read from `uzz/version.md` (a missing or unreadable file means a very old version) and compared numerically with the bundled `uzz/version.md`. For version 0.0.3, upgrading replaces only the bundled workflow skills and the version file; articles are never touched. Like the other Projects view context-menu capabilities, its stories belong to the `project` story domain.
- **Custom Update Center Opt-In**: prompt the user once on first IDE startup to opt in to the Uzzo Workflow custom NetBeans Update Center for receiving plugin updates.
- **User Story Editor**: edit user stories in a form instead of raw markdown. See the [editor domain scope](editor/scope.md).

## In-Scope Capabilities

* **Knowledge Base Node**:
  - [ ] Show an **Uzzo Knowledge Base** node for NetBeans projects that contain a top-level `uzz` folder, for every project type whose logical view supports `NodeFactory` extensions.
  - [ ] Add, remove, and update the node when the `uzz` folder is created, deleted, or renamed.
  - [ ] Refresh the knowledge base from the Projects view so content created or deleted outside NetBeans becomes visible.
  - [ ] Hide meta, OS, editor, and temporary files from the knowledge base tree.
  - [ ] Show the knowledge base version as the node tooltip (e.g. `Uzzo Knowledge Base v0.0.3`) instead of the folder name, read from `uzz/version.md`; show `version unknown` when the file is missing or unreadable, and reflect changes after the file is updated (e.g. by an upgrade or refresh).

* **Section Presentation**:
  - [ ] Render `library`, `project`, `skills`, and `stories` with their Material Design 2 icons.
  - [ ] Keep unchanged folders displayed as plain folder nodes.

* **Dedicated Editor Deck**:
  - [ ] Dock editors for files under `uzz` into the `uzzoKnowledgeBase` deck.
  - [ ] Leave editors outside the knowledge base in the central editor deck.

* **Knowledge Base Initialization**:
  - [ ] Offer an **Initialize Uzzo Knowledge Base** action on Maven projects without a top-level `uzz` folder.
  - [ ] Create the `library`, `project`, `skills`, and `stories` skeleton and seed articles, additively and idempotently (never overwrite or delete existing content).
  - [ ] Take articles and workflow skills from the `uzzo-workflow` dependency, copied verbatim.
  - [ ] Pre-fill project name, version, summary, repository, and toolchain from the Maven `pom.xml`, with user confirmation; leave unknown values as placeholders.
  - [ ] Offer **Repair Uzzo Knowledge Base** on incomplete knowledge bases and report created, skipped, placeholder, and incomplete items.
  - [ ] Show the initialization and repair outcome, and errors, in JavaFX dialogs whose height is capped (long reports scroll).

* **Knowledge Base Upgrade**:
  - [ ] Offer an **Upgrade Knowledge Base** action on the Uzzo Knowledge Base node context menu.
  - [ ] Read the installed version from `uzz/version.md`; treat a missing or unreadable file as a very old version.
  - [ ] Compare it numerically (e.g. `0.0.10` > `0.0.9`) with the version in the bundled `uzz/version.md`.
  - [ ] Gray out the action when the knowledge base is at the bundled version or newer (no downgrades).
  - [ ] Before upgrading, ask for confirmation showing the version change (e.g. `v0.0.2 → v0.0.3`) and the files to be replaced, in a JavaFX dialog whose height is capped (long file lists scroll).
  - [ ] Replace only the bundled skill directories (`kb`, `scope`, `story`, `code`, `uzzo-init`) under `uzz/skills/`, verbatim from the bundle; keep any other skill directories untouched.
  - [ ] Write the bundled `uzz/version.md` at the knowledge base root.
  - [ ] Never modify `library/`, `project/`, or `stories/`.
  - [ ] After the upgrade, show a notification on success (the file list was already confirmed) or a warning listing the failed items.
  - [ ] Bundle `uzzo-workflow-kb` 0.0.3 (the first release shipping `uzz/version.md`).

* **Custom Update Center Opt-In**:
  - [ ] Prompt the user on first IDE startup after plugin installation to opt in to the custom update center.
  - [ ] Re-prompt on each new plugin version installation, but only if the user has not already opted in.
  - [ ] Use the common registration from the JavaFX Toolkit (`ste.netbeans.javafx.UpdateCenterOptIn`), with display name "Ste Plugin Repository".
  - [ ] Use catalog URL `https://stefanofornari.github.io/nb-ste-plugins/updates.xml`, shared with other Ste plugins.
  - [ ] Share the update center and the user's answer with other plugins using the same URL.
  - [ ] Provide a programmatic API (`setUpdateCenterEnabled`) to enable/disable the update center later.

## Out-of-Scope / Future Enhancements

* Initializing non-Maven projects.
* LLM-assisted scoping or story generation from the IDE (handled by the `scope` and `story` skills).
* Version-specific migrations of articles (`library/`, `project/`, `stories/`) in future upgrades; added when a release needs one.
* Downgrading a knowledge base newer than the bundled version.
* Removing or upgrading custom (non-bundled) skills.
* Editing the content of existing articles during initialization (it never modifies them). Editing user stories is covered by the [editor domain scope](editor/scope.md).

## Technical Context & Infrastructure

* **Development Toolchain**: Java 17 + Maven, NetBeans Platform `RELEASE320`, Ikonli 12.3.1, JUnit 5
* **Target Systems/Platforms**: NetBeans IDE 32 or later (module packaged as `nbm`; JavaFX is reliably available to modules only from NetBeans 32), NetBeans projects with an extensible logical view (Maven, Java SE, Java module, Ant freeform, Gradle, web, PHP, Java EE, Ant-based API support)
* **Project Reference Docs**:
  - Project Overview: `uzz/project/overview.md`
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Key Dependencies for Knowledge Base Dialogs
* **JavaFX Toolkit** (`com.github.stefanofornari:nb-javafx-toolkit`) — provides JavaFX and the AtlantaFX Nord theme at runtime (public `javafx.**` and `atlantafx.**` packages); the toolkit has no generic dialog API, so the module's `FxDialog` follows the pattern of `UpdateCenterOptIn` (light or dark following the IDE, always on top). `javafx-controls` and `atlantafx-base` are compile-only (`provided`).
* All module dialogs are JavaFX: messages and confirmations go through `FxDialog.show(KnowledgeBaseMessage)`, the facts form of initialization (`FactsPanel`) through the generic `FxDialog.show(factory, ...)`.

### Key Dependencies for Custom Update Center
* **JavaFX Toolkit** (`com.github.stefanofornari:nb-javafx-toolkit`) — `ste.netbeans.javafx.UpdateCenterOptIn` for the shared opt-in dialog, registration, and catalog refresh (it brings AutoUpdate Services, Progress API, Utilities API, and Window System API transitively)
* **Window System API** (`org.openide.windows`) — `@OnShowing`

### Keywords
- scope
- requirements
- boundaries
- in-scope
- out-of-scope
- upgrade
- version
