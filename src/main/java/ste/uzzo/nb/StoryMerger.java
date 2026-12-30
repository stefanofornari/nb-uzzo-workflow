/*
 * Copyright 2026 the original author or authors from the Uzzo and Uzzo Workflow project
 * (https://stefanofornari.github.io/uzzo-workflow).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package ste.uzzo.nb;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryMarkdown;

/**
 * Writes the fields of a story edited in the form back into the original file
 * text. Only what the form owns is replaced: the title heading, the sections
 * User Story, Status, Dependencies, Technical Context &amp; Constraints and Notes,
 * and the scenarios inside the acceptance criteria code block. Everything else,
 * unknown sections and text around the scenarios included, is kept as it is.
 *
 * <p>The form control only knows the fields it shows, so keeping the rest of the
 * text is up to the caller.
 */
public final class StoryMerger {

    /** Template order of the known sections; the form owns all but the last two. */
    private static final List<String> TEMPLATE = List.of(
            "user story", "status", "dependencies", "technical context & constraints",
            "notes", "acceptance criteria", "references", "keywords");
    private static final List<String> OWNED = TEMPLATE.subList(0, 5);
    private static final String CRITERIA = "acceptance criteria";

    private static final Pattern HEADING = Pattern.compile("^(#{2,4}) +(.*?) *$");
    private static final Pattern SCENARIO = Pattern.compile("^\\s*Scenario( Outline)?:.*");
    private static final String FENCE = "```";

    private StoryMerger() {
    }

    /**
     * @param original the current text of the story file
     * @param story the story as edited in the form
     * @return {@code original} with the sections owned by the form replaced
     */
    public static String merge(String original, UserStory story) {
        List<Section> rendered = sections(new UserStoryMarkdown().render(story));
        List<Section> sections = sections(original);

        for (Section section : sections) {
            if (section.level == 2 && section == firstTitle(sections)) {
                section.heading = firstTitle(rendered).heading;
            } else if (section.level > 2 && OWNED.contains(section.key()) && section == first(sections, section.key())) {
                section.setContent(content(first(rendered, section.key())));
            } else if (section.level > 2 && CRITERIA.equals(section.key()) && section == first(sections, CRITERIA)) {
                section.setContent(scenarios(section.content(), story.scenarios()));
            }
        }
        for (String key : TEMPLATE) {
            if (first(sections, key) == null && (OWNED.contains(key) || CRITERIA.equals(key))) {
                Section template = first(rendered, key);
                List<String> content = content(template);
                if (!content.isEmpty()) {
                    Section added = new Section(template.level, template.heading);
                    added.lines.addAll(content);
                    added.lines.add("");
                    sections.add(insertionPoint(sections, key), added);
                }
            }
        }

        List<String> out = new ArrayList<>();
        for (Section section : sections) {
            section.appendTo(out);
        }
        return String.join("\n", out);
    }

    /** The criteria body with the lines from the first scenario to the end of the code block replaced. */
    private static List<String> scenarios(List<String> body, List<String> scenarios) {
        List<String> lines = new ArrayList<>(body);
        List<String> replacement = String.join("\n\n", scenarios).lines().toList();
        int open = indexOfFence(lines, 0);
        if (open < 0) {
            if (scenarios.isEmpty()) {
                return lines;
            }
            List<String> block = new ArrayList<>();
            if (!lines.isEmpty()) {
                block.add("");
            }
            block.add(FENCE + "gherkin");
            block.addAll(replacement);
            block.add(FENCE);
            lines.addAll(block);
            return lines;
        }
        int close = indexOfFence(lines, open + 1);
        if (close < 0) {
            close = lines.size();
        }
        int start = close;
        for (int i = open + 1; i < close; i++) {
            if (SCENARIO.matcher(lines.get(i)).matches()) {
                start = i;
                break;
            }
        }
        List<String> inserted = new ArrayList<>();
        if (start == close && start > open + 1 && !lines.get(start - 1).isBlank() && !scenarios.isEmpty()) {
            inserted.add("");
        }
        inserted.addAll(replacement);
        lines.subList(start, close).clear();
        lines.addAll(start, inserted);
        return lines;
    }

    private static int indexOfFence(List<String> lines, int from) {
        for (int i = from; i < lines.size(); i++) {
            if (lines.get(i).stripLeading().startsWith(FENCE)) {
                return i;
            }
        }
        return -1;
    }

    /** Index where a missing section goes: after the closest preceding known section, else after the title. */
    private static int insertionPoint(List<Section> sections, String key) {
        for (int k = TEMPLATE.indexOf(key) - 1; k >= 0; k--) {
            Section previous = first(sections, TEMPLATE.get(k));
            if (previous != null) {
                return sections.indexOf(previous) + 1;
            }
        }
        Section title = firstTitle(sections);
        return title == null ? 0 : sections.indexOf(title) + 1;
    }

    private static List<String> content(Section section) {
        return section == null ? List.of() : section.content();
    }

    private static Section first(List<Section> sections, String key) {
        for (Section section : sections) {
            if (section.level > 2 && key.equals(section.key())) {
                return section;
            }
        }
        return null;
    }

    private static Section firstTitle(List<Section> sections) {
        for (Section section : sections) {
            if (section.level == 2) {
                return section;
            }
        }
        return null;
    }

    /** Splits the text into a preamble (level 0) and sections starting at headings outside code blocks. */
    private static List<Section> sections(String text) {
        List<Section> sections = new ArrayList<>();
        Section current = new Section(0, null);
        sections.add(current);
        boolean inFence = false;
        for (String line : text.split("\n", -1)) {
            if (line.stripLeading().startsWith(FENCE)) {
                inFence = !inFence;
            }
            Matcher heading = inFence ? null : HEADING.matcher(line);
            if (heading != null && heading.matches()) {
                current = new Section(heading.group(1).length(), line);
                sections.add(current);
            } else {
                current.lines.add(line);
            }
        }
        return sections;
    }

    /** A heading line (none for the preamble) and the lines that follow it. */
    private static final class Section {

        private final int level;
        private String heading;
        private final List<String> lines = new ArrayList<>();

        private Section(int level, String heading) {
            this.level = level;
            this.heading = heading;
        }

        private String key() {
            Matcher matcher = HEADING.matcher(heading);
            return matcher.matches() ? matcher.group(2).toLowerCase() : "";
        }

        /** The body without the blank lines that separate it from the next section. */
        private List<String> content() {
            int end = lines.size();
            while (end > 0 && lines.get(end - 1).isBlank()) {
                end--;
            }
            int start = 0;
            while (start < end && lines.get(start).isBlank()) {
                start++;
            }
            return lines.subList(start, end);
        }

        /** Replaces the content, keeping the blank lines around it as they were. */
        private void setContent(List<String> content) {
            int start = 0;
            while (start < lines.size() && lines.get(start).isBlank()) {
                start++;
            }
            int end = lines.size();
            while (end > start && lines.get(end - 1).isBlank()) {
                end--;
            }
            List<String> copy = new ArrayList<>(content);
            lines.subList(start, end).clear();
            lines.addAll(start, copy);
        }

        private void appendTo(List<String> out) {
            if (heading != null) {
                out.add(heading);
            }
            out.addAll(lines);
        }
    }
}
