# Project Name: Uzzo Workflow for Netbeans
**Version:** 0.0.0-SNAPSHOT

## Overall Description

A NetBeans module that integrates the Uzzo knowledge base into the IDE for NetBeans projects. Whenever a project contains a top-level `uzz` directory, it surfaces that directory in the Projects tree, decorates the knowledge base sections, and redirects documents opened from the knowledge base into a dedicated editor deck.

Functional domains:
- **Knowledge Base Node**: surface the project's `uzz` folder in the NetBeans logical view and keep it in sync with the file system.
- **Section Presentation**: give the `library`, `project`, `skills`, and `stories` folders their dedicated icons while keeping normal folder behaviour.
- **Dedicated Editor Deck**: dock documents opened from inside `uzz` into a separate editor deck on the right of the IDE.
- **Knowledge Base Initialization**: create or complete the `uzz` knowledge base of an existing Maven project from the IDE, programmatically (no LLM), equivalent to the `uzzo-init` skill and using the content shipped by the `uzzo-workflow` dependency.
- **Custom Update Center Opt-In**: prompt the user once on first IDE startup to opt in to the Uzzo Workflow custom NetBeans Update Center for receiving plugin updates.

## In-Scope Capabilities

* **Knowledge Base Node**:
  - [ ] Show an **Uzzo Knowledge Base** node for NetBeans projects that contain a top-level `uzz` folder, for every project type whose logical view supports `NodeFactory` extensions.
  - [ ] Add, remove, and update the node when the `uzz` folder is created, deleted, or renamed.
  - [ ] Refresh the knowledge base from the Projects view so content created or deleted outside NetBeans becomes visible.
  - [ ] Hide meta, OS, editor, and temporary files from the knowledge base tree.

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
* Updating or upgrading already installed skills to a newer `uzzo-workflow` version.
* Editing the content of existing articles (initialization never modifies them).

## Technical Context & Infrastructure

* **Development Toolchain**: Java 17 + Maven, NetBeans Platform `RELEASE280`, Ikonli 12.3.1, JUnit 5
* **Target Systems/Platforms**: NetBeans IDE (module packaged as `nbm`), NetBeans projects with an extensible logical view (Maven, Java SE, Java module, Ant freeform, Gradle, web, PHP, Java EE, Ant-based API support)
* **Project Reference Docs**:
  - Project Overview: `uzz/project/overview.md`
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Key Dependencies for Custom Update Center
* **JavaFX Toolkit** (`com.github.stefanofornari:nb-javafx-toolkit`) — `ste.netbeans.javafx.UpdateCenterOptIn` for the shared opt-in dialog, registration, and catalog refresh (it brings AutoUpdate Services, Progress API, Utilities API, and Window System API transitively)
* **Window System API** (`org.openide.windows`) — `@OnShowing`

### Keywords
- scope
- requirements
- boundaries
- in-scope
- out-of-scope
