# editor/US-000013 — Implementation Notes

Technical notes for [Open a User Story in a Form Editor](US-000013.md).

1. `StoryNode` replaces the plain `FilterNode` of story files and only changes the preferred action. The context menu "Open" still opens the markup until editor/US-000014.
2. `StoryEditorWindow` hosts `UserStoryEditor` in a `JFXPanel`; it is not restored after an IDE restart.
3. To verify: the toolkit version used includes `ste-fx-controls`, exports its `ste.fx.controls.**` packages and `org.kordamp.ikonli.**`, and `nb-javafx-toolkit.version` in `pom.xml` points to it.
4. Not verified yet: the code and tests were written without access to Maven Central, so nothing was compiled or run.
5. Opening, docking, re-activation and the markup fallback have no automated test; check them in the IDE.

### Keywords
- implementation-notes
- user-story
- editor
