# project/US-000012 — Implementation Notes

Technical notes for [Upgrade the Knowledge Base to the Bundled Version](US-000012.md).

1. `uzzo-workflow-kb` is bumped from 0.0.0 to 0.0.3, the first release shipping `uzz/version.md`; the existing initialization and repair tests pass unchanged with it.
2. `KnowledgeBaseVersion` gains `of(KnowledgeBaseContent)` for the bundled version and `compare`, which compares components numerically by their leading digits (missing components count as 0, `1.0` equals `1.0.0`); `null` (no or unreadable `version.md`) is older than any version.
3. `KnowledgeBaseUpgrader` separates planning from writing. `plan` refreshes the tree, then derives the bundled skill directories from the bundle paths (`skills/<name>/`), so the set follows the bundle rather than a hard-coded list. It returns `replaced` (bundled skill files plus `version.md`), `removed` (files inside a bundled skill directory the bundle no longer ships) and `kept` (other skill directories). `available()` is true only when the bundle has a version newer than the installed one.
4. `upgrade` writes the skill files, removes obsolete ones, and writes `version.md` last and only if nothing failed; a partial upgrade therefore keeps the old version and stays retryable. Failures are reported as `path: reason`.
5. `UpgradeKnowledgeBaseAction` overrides `isEnabled` to evaluate the versions each time, and its popup presenter copies that state, so the menu item is grayed out without listeners on `version.md`. `actionPerformed` runs planning, the OK/Cancel confirmation and the upgrade on the default `RequestProcessor`; Cancel writes nothing. After the upgrade the tree is refreshed so the tooltip (project/US-000011) shows the new version. Success is shown as a `NotificationDisplayer` balloon (`The knowledge base was upgraded to v0.0.3.`) rather than a dialog, since the user has just confirmed the file list; only failures open a warning dialog, listing just the failed items.
6. The node now offers Repair, Upgrade and Refresh, in this order.
7. `KnowledgeBaseInitializer` now also copies the bundled `version.md` verbatim (additive: an existing one is kept), so a freshly initialized or repaired knowledge base is at the bundled version and the upgrade action is grayed out.
8. The confirmation and the failure warning are JavaFX dialogs (`FxDialog`), not `NotifyDescriptor`s: `confirmation` and `failure` return a `KnowledgeBaseMessage` (type, title, text) that `FxDialog` shows as an AtlantaFX Nord `Alert` (light or dark following the IDE), like the toolkit's `UpdateCenterOptIn`. Every message shows the module's `lamp-128x64.png` (the update center logo) in place of the standard information, warning, error or question icon; the type still sets the window title style and buttons. The text sits in a `ScrollPane` capped at `FxDialog.MAX_CONTENT_HEIGHT`, so a long file list scrolls instead of growing the dialog past the screen; long paths scroll horizontally. `FxDialog.show` blocks the calling `RequestProcessor` thread until the user answers, and returns true only for OK. Cancel or closing the window writes nothing.

### Keywords
- implementation-notes
- upgrade
- version
- skills
