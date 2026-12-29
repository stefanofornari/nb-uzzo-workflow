# Project Name: Uzzo Workflow for Netbeans (domain: editor)
**Version:** 0.0.2

## Overall Description
A form-based editor for user stories, opened from the Uzzo Knowledge Base tree. It applies only to `US-NNNNNN.md` files under `uzz/stories/`, based on the `UserStoryEditor` control of `ste-fx-controls`.

Decisions:
- The editor saves like any NetBeans editor and must not lose story content.
- Domain and ID can be changed, after a confirmation. References in other files are checked by hand.
- IDs are unique across all domains.

## In-Scope Capabilities
* **Opening**:
  - [ ] Double-click on a story file opens the story editor in the Uzzo deck.
  - [ ] The context menu adds "Open as Markup" (the current behaviour) and "Open as plain text".
  - [ ] A story that cannot be parsed opens as markup, with a warning.
* **Editing and Saving**:
  - [ ] Modified marker, Ctrl+S, Save All and a prompt on close.
  - [ ] Saving updates the story title and status in `stories/index.md`.
  - [ ] If the file changes on disk while there are unsaved edits, ask which version to keep.
* **Domain and ID Change**:
  - [ ] The user can change the domain, the ID (`US-NNNNNN`) or both, shown as separate fields.
  - [ ] On save, show one confirmation: the story moves, its qualified ID changes and all references must be checked by hand, including the link in its own `notes.md`.
  - [ ] On confirmation, move the story folder (including `notes.md`), rename the story file if the ID changed, and update the heading and `stories/index.md`.
  - [ ] On cancel, write and move nothing; the edits stay unsaved.
  - [ ] Refuse an ID that is not `US-` followed by 6 digits, or an invalid domain.
  - [ ] Refuse an ID already taken in any domain.
* **Story Editor Control (`ste-fx-controls`)**:
  - [ ] Support the `CLOSED` status.
  - [ ] Keep unknown sections and other unrecognised text on save.
  - [ ] Make the library available to the module.

## Out-of-Scope / Future Enhancements
* Updating references in other files (including `notes.md`) automatically.
* A form editor for `notes.md`, `scope.md` or other articles.
* Opening the editor from the story folder.
* Creating or deleting stories.
* Editing references and keywords in the form (they are kept as they are).

## Technical Context & Infrastructure
* **Development Toolchain**: Java 21, Maven, NetBeans Platform `RELEASE280`, JavaFX
* **Target Systems/Platforms**: NetBeans IDE module (`nbm`)
* **Project Reference Docs**:
  - Main Scope: [scope.md](../scope.md)
  - Coding Standard: `uzz/project/coding_standard.md`
  - Development Framework: `uzz/project/development_framework.md`

### Keywords
- user-story
- editor
- domain
- story-id
- context-menu
- scope
