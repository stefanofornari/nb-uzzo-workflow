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

import java.beans.BeanInfo;
import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;
import javax.swing.Action;
import org.junit.jupiter.api.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.nodes.AbstractNode;
import org.openide.nodes.Children;
import org.openide.nodes.Node;

import static org.assertj.core.api.BDDAssertions.then;

class StoryNodeTest {

    @Test
    void only_the_story_file_opens_in_the_story_editor() throws IOException {
        FileObject uzz = FileUtil.createMemoryFileSystem().getRoot().createFolder("uzz");
        FileUtil.createData(uzz, "stories/editor/US-000013/US-000013.md");
        FileUtil.createData(uzz, "stories/editor/US-000013/notes.md");

        Node folder = child(child(child(new UzzoKnowledgeBaseNode(uzz), "stories"), "editor"), "US-000013");

        then(child(folder, "US-000013").getPreferredAction()).isInstanceOf(OpenStoryAction.class);
        then(child(folder, "notes").getPreferredAction()).isNotInstanceOf(OpenStoryAction.class);
    }

    @Test
    void a_story_file_has_its_own_icon() throws IOException {
        FileObject uzz = FileUtil.createMemoryFileSystem().getRoot().createFolder("uzz");
        FileObject file = FileUtil.createData(uzz, "stories/editor/US-000013/US-000013.md");
        Node original = new AbstractNode(Children.LEAF);

        Node story = new StoryNode(original, file);

        then(story.getIcon(BeanInfo.ICON_COLOR_16x16))
                .isNotSameAs(original.getIcon(BeanInfo.ICON_COLOR_16x16));
        then(story.getOpenedIcon(BeanInfo.ICON_COLOR_16x16))
                .isSameAs(story.getIcon(BeanInfo.ICON_COLOR_16x16));
    }

    @Test
    void a_story_offers_open_as_markup_and_open_as_plain_text() throws IOException {
        Node folder = storyFolder();

        then(actions(child(folder, "US-000013")))
                .hasAtLeastOneElementOfType(OpenAsMarkupAction.class)
                .hasAtLeastOneElementOfType(OpenAsPlainTextAction.class);
    }

    @Test
    void other_files_do_not_offer_open_as_markup_or_plain_text() throws IOException {
        Node folder = storyFolder();

        then(actions(child(folder, "notes")))
                .noneMatch(a -> a instanceof OpenAsMarkupAction || a instanceof OpenAsPlainTextAction);
    }

    @Test
    void the_generic_open_item_is_replaced_on_a_story() throws IOException {
        Node folder = storyFolder();

        then(actions(child(folder, "US-000013")))
                .noneMatch(a -> a.getClass().getName().equals("org.openide.actions.OpenAction"));
    }

    private static Node storyFolder() throws IOException {
        FileObject uzz = FileUtil.createMemoryFileSystem().getRoot().createFolder("uzz");
        FileUtil.createData(uzz, "stories/editor/US-000013/US-000013.md");
        FileUtil.createData(uzz, "stories/editor/US-000013/notes.md");
        return child(child(child(new UzzoKnowledgeBaseNode(uzz), "stories"), "editor"), "US-000013");
    }

    private static Action[] actions(Node node) {
        return Arrays.stream(node.getActions(true)).filter(Objects::nonNull).toArray(Action[]::new);
    }

    private static Node child(Node parent, String name) {
        for (Node node : parent.getChildren().getNodes(true)) {
            // files are named with or without extension depending on the loader
            if (node.getName().equals(name) || node.getName().equals(name + ".md")) {
                return node;
            }
        }
        throw new AssertionError("no node " + name);
    }
}
