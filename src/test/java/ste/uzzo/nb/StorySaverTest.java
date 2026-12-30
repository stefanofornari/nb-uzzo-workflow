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

import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryMarkdown;
import ste.fx.control.userstory.UserStoryStatus;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;

class StorySaverTest {

    private static final String INDEX = """
            # Stories Index

            ## Editor

            | id | title | status |
            |----|-------|--------|
            | editor/US-000013 | Open a User Story in a Form Editor | WIP |
            | editor/US-000016 | Edit and Save a User Story | TODO |

            ### Keywords
            - stories
            """;

    private final FileObject root = FileUtil.createMemoryFileSystem().getRoot();

    @Test
    void the_row_of_the_story_shows_the_new_title_and_status() {
        then(StorySaver.updateIndex(INDEX, "editor/US-000016", "Edit, Save", UserStoryStatus.DONE))
                .isEqualTo(INDEX.replace("| Edit and Save a User Story | TODO |", "| Edit, Save | DONE |"));
    }

    @Test
    void other_rows_are_left_as_they_are() {
        then(StorySaver.updateIndex(INDEX, "editor/US-000013", "Open", UserStoryStatus.DONE))
                .isEqualTo(INDEX.replace("| Open a User Story in a Form Editor | WIP |", "| Open | DONE |"));
    }

    @Test
    void an_index_without_the_story_is_unchanged() {
        then(StorySaver.updateIndex(INDEX, "editor/US-000099", "X", UserStoryStatus.DONE)).isEqualTo(INDEX);
    }

    @Test
    void a_pipe_in_the_title_does_not_break_the_table() {
        then(StorySaver.updateIndex(INDEX, "editor/US-000016", "A | B", UserStoryStatus.TODO))
                .contains("| editor/US-000016 | A \\| B | TODO |");
    }

    @Test
    void saving_writes_the_story_and_updates_the_index() throws IOException {
        FileObject index = write("uzz/stories/index.md", INDEX);
        FileObject file = write("uzz/stories/editor/US-000016/US-000016.md", story());
        UserStory story = new UserStoryMarkdown().parse(file.asText("UTF-8"));
        story.domain("editor");
        story.title("Edited");
        story.status(UserStoryStatus.DONE);

        StorySaver.save(file, story);

        then(file.asText("UTF-8")).contains("Edited").contains("DONE");
        then(index.asText("UTF-8")).contains("| editor/US-000016 | Edited | DONE |")
                .contains("| editor/US-000013 | Open a User Story in a Form Editor | WIP |");
    }

    @Test
    void saving_a_closed_story_keeps_what_the_form_does_not_show() throws IOException {
        write("uzz/stories/index.md", INDEX);
        FileObject file = write("uzz/stories/editor/US-000016/US-000016.md", story()
                .replace("TODO", "CLOSED")
                .replace("```gherkin\n", "Read this first.\n\n```gherkin\nBackground:\n  Given a project\n\n")
                .replace("### Keywords", "#### Open Questions\n- who reviews?\n\n### Keywords"));
        UserStory story = new UserStoryMarkdown().parse(file.asText("UTF-8"));
        story.domain("editor");
        story.title("Edited");

        StorySaver.save(file, story);

        then(file.asText("UTF-8")).contains("CLOSED").contains("Read this first.")
                .contains("Background:\n  Given a project").contains("#### Open Questions\n- who reviews?");
    }

    @Test
    void a_story_without_index_is_still_saved() throws IOException {
        FileObject file = write("uzz/stories/editor/US-000016/US-000016.md", story());
        UserStory story = new UserStoryMarkdown().parse(file.asText("UTF-8"));
        story.domain("editor");
        story.title("Edited");

        StorySaver.save(file, story);

        then(file.asText("UTF-8")).contains("Edited");
    }

    @Test
    void a_file_that_cannot_be_written_fails_the_save() throws IOException {
        FileObject file = write("uzz/stories/editor/US-000016/US-000016.md", story());
        UserStory story = new UserStoryMarkdown().parse(file.asText("UTF-8"));
        file.lock();  // memory file system: a locked file refuses a new lock

        thenThrownBy(() -> StorySaver.save(file, story)).isInstanceOf(IOException.class);
    }

    @Test
    void any_change_to_the_story_is_reported() {
        UserStory story = new UserStoryMarkdown().parse(story());
        AtomicInteger changes = new AtomicInteger();
        StorySaver.onChange(story, changes::incrementAndGet);

        story.title("Other");
        story.status(UserStoryStatus.DONE);
        story.scenarios().add("Scenario: new");
        story.dependencies().clear();

        then(changes.get()).isEqualTo(4);
    }

    private FileObject write(String path, String text) throws IOException {
        FileObject file = FileUtil.createData(root, path);
        try (OutputStream out = file.getOutputStream()) {
            out.write(text.getBytes(UTF_8));
        }
        return file;
    }

    private static String story() {
        return """
                ## editor/US-000016 — Edit and Save a User Story

                ### User Story

                ```
                AS A Uzzo workflow user
                I WANT to edit a story
                SO THAT it is saved
                ```

                #### Status
                TODO

                #### Dependencies
                - editor/US-000013

                ### Acceptance Criteria

                ```gherkin
                Scenario: Save
                  Given a modified story
                  When  the user saves
                  Then  the file contains the changes
                ```

                ### Keywords
                - editor
                """;
    }
}
