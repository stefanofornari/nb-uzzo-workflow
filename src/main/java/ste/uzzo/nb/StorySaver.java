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
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.beans.Observable;
import javafx.collections.ListChangeListener;
import org.openide.filesystems.FileLock;
import org.openide.filesystems.FileObject;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryMarkdown;
import ste.fx.control.userstory.UserStoryStatus;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Saves a user story edited in the form: merges the edits into the story file
 * (see {@link StoryMerger}) and updates the
 * row of the story in {@code uzz/stories/index.md}, leaving the other rows as
 * they are.
 */
public final class StorySaver {

    private static final String INDEX = "index.md";

    private StorySaver() {
    }

    /**
     * Writes the story to its file, then updates its row in the stories index,
     * if there is one.
     *
     * @throws IOException if the story file or the index cannot be written
     */
    public static void save(FileObject file, UserStory story) throws IOException {
        String original = file.asText("UTF-8");
        write(file, original.isBlank()
                ? new UserStoryMarkdown().render(story)
                : StoryMerger.merge(original, story));
        FileObject index = StoryFiles.storiesFolder(file).getFileObject(INDEX);
        if (index != null) {
            String qualifiedId = StoryFiles.domain(file) + "/" + file.getName();
            String text = index.asText("UTF-8");
            String updated = updateIndex(text, qualifiedId, story.title(), story.status());
            if (!updated.equals(text)) {
                write(index, updated);
            }
        }
    }

    /** The index text with the row of the given story showing the title and status. */
    public static String updateIndex(String index, String qualifiedId, String title, UserStoryStatus status) {
        Pattern row = Pattern.compile("(?m)^\\|[ \\t]*" + Pattern.quote(qualifiedId) + "[ \\t]*\\|.*\\|[ \\t]*$");
        Matcher matcher = row.matcher(index);
        String replacement = "| " + qualifiedId + " | " + title.replace("|", "\\|") + " | " + status + " |";
        return matcher.replaceFirst(Matcher.quoteReplacement(replacement));
    }

    /** Calls {@code listener} whenever a field of the story changes. */
    public static void onChange(UserStory story, Runnable listener) {
        for (Observable property : List.of(story.idProperty(), story.domainProperty(), story.titleProperty(),
                story.roleProperty(), story.wantProperty(), story.soThatProperty(), story.statusProperty(),
                story.technicalContextProperty(), story.notesProperty())) {
            property.addListener(o -> listener.run());
        }
        ListChangeListener<String> lists = change -> listener.run();
        story.dependencies().addListener(lists);
        story.scenarios().addListener(lists);
        story.references().addListener(lists);
        story.keywords().addListener(lists);
    }

    private static void write(FileObject file, String text) throws IOException {
        FileLock lock = file.lock();
        try (OutputStream out = file.getOutputStream(lock)) {
            out.write(text.getBytes(UTF_8));
        } finally {
            lock.releaseLock();
        }
    }
}
