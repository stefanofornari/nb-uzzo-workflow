# editor/US-000014 — Implementation Notes

Technical notes for [Open a User Story as Markup or Plain Text](US-000014.md).

1. `StoryNode.getActions` puts "Open" (form editor), "Open as Markup" and "Open as plain text" at the top and drops the generic `org.openide.actions.OpenAction` of the markdown node, matched by class name to avoid a dependency on `org-openide-actions`. Other files keep the node of the loader, so they get none of the items.
2. `OpenAsMarkupAction` calls the node's `OpenCookie`, as double-click did before editor/US-000013; `OpenStoryAction` reuses it for the markup fallback.
3. `PlainTextEditorSupport` is a `CloneableEditorSupport` with MIME type `text/plain` and its own file environment, so the markdown plugin is bypassed. There is one support per file (weak map), so a second "Open as plain text" activates the same editor. The editor's activated node is the file's data object node, which lets `UzzoDeckHook` dock it in the Uzzo deck. Added `org-openide-text` to `pom.xml`.
4. Trade-off: the plain text editor and the markup editor of the same file use separate documents; opening both and editing both is not coordinated (see editor/US-000017 for external changes).
5. Docking and the context menu rendering have no automated test; they were checked by hand in the IDE.

### Keywords
- implementation-notes
- user-story
- context-menu
- plain-text
