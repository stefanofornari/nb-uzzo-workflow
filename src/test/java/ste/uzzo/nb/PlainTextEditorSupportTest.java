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
import javax.swing.text.StyledDocument;
import org.junit.jupiter.api.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

import static org.assertj.core.api.BDDAssertions.then;

class PlainTextEditorSupportTest {

    private static final String STORY = "## editor/US-000014 — Title\n\n#### Status\nWIP\n";

    @Test
    void a_story_is_edited_as_plain_text() throws Exception {
        FileObject file = story();

        StyledDocument document = PlainTextEditorSupport.of(file).openDocument();

        then(document.getText(0, document.getLength())).isEqualTo(STORY);
    }

    @Test
    void the_same_file_has_one_editor() throws IOException {
        FileObject one = story();
        FileObject other = FileUtil.createData(one.getParent().getParent(), "US-000015/US-000015.md");

        then(PlainTextEditorSupport.of(one)).isSameAs(PlainTextEditorSupport.of(one));
        then(PlainTextEditorSupport.of(one)).isNotSameAs(PlainTextEditorSupport.of(other));
    }

    @Test
    void saving_writes_the_raw_text() throws Exception {
        FileObject file = story();
        PlainTextEditorSupport support = PlainTextEditorSupport.of(file);
        StyledDocument document = support.openDocument();

        document.insertString(document.getLength(), "more\n", null);
        support.saveDocument();

        then(file.asText("UTF-8")).isEqualTo(STORY + "more\n");
        then(support.isModified()).isFalse();
    }

    private static FileObject story() throws IOException {
        FileObject uzz = FileUtil.createMemoryFileSystem().getRoot().createFolder("uzz");
        FileObject file = FileUtil.createData(uzz, "stories/editor/US-000014/US-000014.md");
        file.getParent().getParent().createFolder("US-000015");
        try (var out = file.getOutputStream()) {
            out.write(STORY.getBytes("UTF-8"));
        }
        return file;
    }
}
