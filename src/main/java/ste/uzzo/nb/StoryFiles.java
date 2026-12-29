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

import java.util.regex.Pattern;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/** Tells which files of the knowledge base are user stories. */
public final class StoryFiles {

    private static final Pattern STORY = Pattern.compile("US-\\d{6}\\.md");

    private StoryFiles() {
    }

    /** A {@code US-NNNNNN.md} file under {@code uzz/stories/}. */
    public static boolean isUserStory(FileObject file) {
        return STORY.matcher(file.getNameExt()).matches() && storiesFolder(file) != null;
    }

    /** The domain of a user story file, e.g. {@code core/ui}. */
    public static String domain(FileObject story) {
        String domain = FileUtil.getRelativePath(storiesFolder(story), story.getParent().getParent());
        return domain == null ? "" : domain;
    }

    /** The {@code uzz/stories} folder containing the file, or null. */
    public static FileObject storiesFolder(FileObject file) {
        for (FileObject f = file.getParent(); f != null; f = f.getParent()) {
            if ("stories".equals(f.getNameExt()) && f.getParent() != null
                    && UzzoKnowledgeBaseNodeFactory.FOLDER_NAME.equals(f.getParent().getNameExt())) {
                return f;
            }
        }
        return null;
    }
}
