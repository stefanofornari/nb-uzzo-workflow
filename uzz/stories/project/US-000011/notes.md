# project/US-000011 — Implementation Notes

Technical notes for [Show the Knowledge Base Version on the Node Tooltip](US-000011.md).

1. `KnowledgeBaseVersion` holds the version logic shared with project/US-000012: `parse` extracts `x.y.z` from the `**Version**: x.y.z` line of `version.md`, `of(uzzDir)` reads `uzz/version.md` and returns `null` when the file is missing, not a file, unreadable, or has no version line.
2. `of` refreshes `uzzDir` and reads the file on every call, so the tooltip follows changes made by an upgrade or an external tool without caching or listeners.
3. `UzzoKnowledgeBaseNode.getShortDescription` overrides the folder delegate's tooltip with `Uzzo Knowledge Base v{0}` or `Uzzo Knowledge Base version unknown` (`@Messages`).
4. Trade-off: the read happens on the Event Dispatch Thread when the tooltip is requested; it is acceptable because `version.md` is a few hundred bytes.

### Keywords
- implementation-notes
- tooltip
- version
