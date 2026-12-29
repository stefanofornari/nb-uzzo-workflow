# editor/US-000016 — Implementation Notes

Technical notes for [Edit and Save a User Story](US-000016.md).

1. `StorySaver` holds the testable logic: it renders the story with `UserStoryMarkdown`, writes the file, and replaces only the row `| <domain>/<id> | ... |` of `uzz/stories/index.md` (title pipes escaped as `\|`). A missing index or row is not an error.
2. `StorySaver.onChange` listens to every property and list of `UserStory`; `UserStoryEditor` has no "dirty" event of its own.
3. `StoryEditorWindow` puts an `AbstractSavable` in its lookup and in the global registry while modified, so Ctrl+S, Save All and the IDE exit prompt work without a `DataObject`. The modified marker is the bold tab name, as for NetBeans editors.
4. The close prompt (Save / Discard / Cancel) uses `DialogDisplayer`, not `FxDialog`: `canClose()` runs on the Event Dispatch Thread, where `FxDialog.show` must not be called. A failed Ctrl+S or Save All is reported by NetBeans itself (the exception is rethrown, so the window stays modified); no second dialog of ours. Only a failed save from the close prompt, which NetBeans does not report, is shown with `DialogDisplayer`.
5. Domain is read-only via `domainEditable(false)`. `UserStoryEditor` has no switch to lock the ID field only, so the ID stays editable until editor/US-000018; an edited ID is saved into the heading but the file is not moved.
6. The story is rendered on the thread that calls save (EDT), while the form changes it on the JavaFX thread; acceptable for a user-triggered save.
7. Not verified automatically: tab marker, Ctrl+S, Save All and the close prompt; check them in the IDE. Content preservation depends on editor/US-000015 (still `TODO`).
8. No caret or focus border in the form: `org.netbeans.libs.javafx` exports `javafx.css.*` but not `javafx.css.converter`, so Ikonli `FontIcon` styling fails (`NoClassDefFoundError: SizeConverter`). Fixed in nb-javafx-toolkit 0.1.2 with patched `FontIcon`/`StackedFontIcon` using `javafx.css.StyleConverter`; this module needs that toolkit version.

### Keywords
- implementation-notes
- user-story
- editor
- save
- index
