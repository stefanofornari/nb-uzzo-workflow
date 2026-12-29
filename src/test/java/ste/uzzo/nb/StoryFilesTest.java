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
import org.junit.jupiter.api.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

import static org.assertj.core.api.BDDAssertions.then;

class StoryFilesTest {

    private final FileObject root = FileUtil.createMemoryFileSystem().getRoot();

    @Test
    void a_numbered_file_under_stories_is_a_user_story() throws IOException {
        then(StoryFiles.isUserStory(file("uzz/stories/editor/US-000013/US-000013.md"))).isTrue();
    }

    @Test
    void other_files_are_not_user_stories() throws IOException {
        then(StoryFiles.isUserStory(file("uzz/stories/editor/US-000013/notes.md"))).isFalse();
        then(StoryFiles.isUserStory(file("uzz/stories/index.md"))).isFalse();
        then(StoryFiles.isUserStory(file("uzz/library/US-000001.md"))).isFalse();
        then(StoryFiles.isUserStory(file("docs/stories/US-000002.md"))).isFalse();
    }

    @Test
    void the_domain_is_the_path_between_stories_and_the_story_folder() throws IOException {
        then(StoryFiles.domain(file("uzz/stories/core/ui/US-000002/US-000002.md"))).isEqualTo("core/ui");
    }

    private FileObject file(String path) throws IOException {
        return FileUtil.createData(root, path);
    }
}
