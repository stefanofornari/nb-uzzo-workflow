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

import org.junit.jupiter.api.Test;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryMarkdown;
import ste.fx.control.userstory.UserStoryStatus;

import static org.assertj.core.api.BDDAssertions.then;

public class StoryMergerTest {

    private static final String STORY = """
            ## editor/US-000015 — Keep Content

            ### User Story

            ```
            AS A Uzzo workflow user
            I WANT my text kept
            SO THAT nothing is lost
            ```

            #### Status
            TODO

            #### Dependencies
            - None

            #### Notes
            1. A note.

            #### Open Questions
            - Who reviews?

            ### Acceptance Criteria

            Read this first.

            ```gherkin
            Background:
              Given a project

            Scenario: First
              Given a
              When  b
              Then  c
            ```

            A closing sentence.

            ### References
            - [Scope](../scope.md)

            ### Keywords
            - editor
            """;

    private static UserStory parse(String text) {
        return new UserStoryMarkdown().parse(text);
    }

    @Test
    void an_unchanged_story_leaves_the_file_as_it_is() {
        then(StoryMerger.merge(STORY, parse(STORY))).isEqualTo(STORY);
    }

    @Test
    void edited_fields_replace_their_sections_and_the_rest_is_kept() {
        UserStory story = parse(STORY);
        story.title("Kept Content");
        story.status(UserStoryStatus.CLOSED);
        story.notes("1. Another note.");

        String merged = StoryMerger.merge(STORY, story);

        then(merged).isEqualTo(STORY
                .replace("Keep Content", "Kept Content")
                .replace("#### Status\nTODO", "#### Status\nCLOSED")
                .replace("1. A note.", "1. Another note."));
    }

    @Test
    void scenarios_are_replaced_and_the_text_around_them_is_kept() {
        UserStory story = parse(STORY);
        story.scenarios().setAll("Scenario: One\n  Then  x", "Scenario: Two\n  Then  y");

        String merged = StoryMerger.merge(STORY, story);

        then(merged).isEqualTo(STORY.replace(
                "Scenario: First\n  Given a\n  When  b\n  Then  c\n",
                "Scenario: One\n  Then  x\n\nScenario: Two\n  Then  y\n"));
    }

    @Test
    void a_missing_section_with_a_value_is_added_in_template_position() {
        UserStory story = parse(STORY);
        story.technicalContext("* Java 21");

        String merged = StoryMerger.merge(STORY, story);

        then(merged).contains("#### Dependencies\n- None\n\n#### Technical Context & Constraints\n* Java 21\n\n#### Notes\n");
    }

    @Test
    void a_missing_section_without_a_value_is_not_added() {
        then(StoryMerger.merge(STORY, parse(STORY))).doesNotContain("Technical Context");
    }

    @Test
    void an_emptied_section_keeps_its_heading() {
        String text = STORY.replace("- None", "- editor/US-000013");
        UserStory story = parse(text);
        story.notes("");
        story.dependencies().clear();

        String merged = StoryMerger.merge(text, story);

        then(merged).contains("#### Dependencies\n- None\n\n#### Notes\n\n#### Open Questions\n");
    }

    @Test
    void scenarios_are_added_to_criteria_without_a_code_block() {
        String text = STORY.replaceAll("(?s)### Acceptance Criteria\n.*?A closing sentence.\n", "### Acceptance Criteria\n\nTo be written.\n");
        UserStory story = parse(text);
        story.scenarios().setAll("Scenario: One\n  Then  x");

        then(StoryMerger.merge(text, story))
                .contains("### Acceptance Criteria\n\nTo be written.\n\n```gherkin\nScenario: One\n  Then  x\n```\n\n### References");
    }
}
