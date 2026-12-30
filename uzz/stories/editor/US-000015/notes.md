# editor/US-000015 — Implementation Notes

Technical notes for [Keep All Story Content in the Form Editor](US-000015.md).

1. `ste-fx-controls` only knows the sections it shows; it cannot keep text it never sees. Keeping content is the caller's job: `StorySaver` replaces the sections the form owns in the file text and leaves everything else as it is.
2. `CLOSED` was missing from `UserStoryStatus` (the standard lists `TODO`, `WIP`, `DONE`, `BLOCKED`, `CLOSED`); added in `ste-fx-controls`, covered there by user-story-editor/US-000064.
3. `StoryMerger` splits the file at headings outside code blocks and replaces only the title heading, User Story, Status, Dependencies, Technical Context & Constraints and Notes (first occurrence of each), plus the lines from the first `Scenario:` to the end of the first criteria code block. Blank lines around each section are kept, so an unchanged story is written back byte for byte. References and keywords are not edited by the form and are never touched.
4. A section the file lacks is added only if the form gives it a value, after the closest preceding known section in template order. An emptied section keeps its heading (Dependencies gets `- None`). Criteria without a code block get a new `gherkin` block after their text.
5. A blank file is written with the full template rendering.
6. At runtime the module needs an `nb-javafx-toolkit` build that bundles the updated `ste-fx-controls`.

### Keywords
- implementation-notes
- user-story
- ste-fx-controls
- save
- data-loss
