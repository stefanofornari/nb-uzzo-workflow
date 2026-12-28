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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/**
 * Upgrades a knowledge base to the version bundled with the module. Only the
 * bundled skill directories under {@code skills/} and {@code version.md} are
 * replaced; other skill directories and all articles are left untouched.
 */
final class KnowledgeBaseUpgrader {

    private static final String SKILLS = "skills/";

    /**
     * What an upgrade would do. Paths are relative to the knowledge base root;
     * kept skill directories end with {@code /}.
     */
    record Plan(String installed, String bundled, List<String> replaced, List<String> removed, List<String> kept) {

        /** True when the bundle is newer than the knowledge base. */
        boolean available() {
            return bundled != null && KnowledgeBaseVersion.compare(installed, bundled) < 0;
        }
    }

    /** What an upgrade did; {@code failed} entries are {@code path: reason}. */
    record Result(String version, List<String> replaced, List<String> removed, List<String> kept, List<String> failed) {
    }

    private KnowledgeBaseUpgrader() {
    }

    static Plan plan(FileObject uzzDir, KnowledgeBaseContent content) throws IOException {
        RefreshKnowledgeBaseAction.refreshRecursively(uzzDir);
        List<String> bundle = content.paths();
        Set<String> skillDirs = new TreeSet<>();
        List<String> replaced = new ArrayList<>();
        for (String path : bundle) {
            if (path.startsWith(SKILLS) && path.indexOf('/', SKILLS.length()) > 0) {
                skillDirs.add(path.substring(0, path.indexOf('/', SKILLS.length()) + 1));
                replaced.add(path);
            }
        }
        if (bundle.contains(KnowledgeBaseVersion.FILE_NAME)) {
            replaced.add(KnowledgeBaseVersion.FILE_NAME);
        }
        Collections.sort(replaced);

        List<String> removed = new ArrayList<>();
        List<String> kept = new ArrayList<>();
        FileObject skills = uzzDir.getFileObject(SKILLS);
        if (skills != null && skills.isFolder()) {
            for (FileObject dir : skills.getChildren()) {
                String name = SKILLS + dir.getNameExt() + "/";
                if (!dir.isFolder()) {
                    continue;
                }
                if (!skillDirs.contains(name)) {
                    kept.add(name);
                    continue;
                }
                Enumeration<? extends FileObject> files = dir.getData(true);
                while (files.hasMoreElements()) {
                    String path = FileUtil.getRelativePath(uzzDir, files.nextElement());
                    if (!bundle.contains(path)) {
                        removed.add(path);
                    }
                }
            }
        }
        Collections.sort(removed);
        Collections.sort(kept);
        return new Plan(KnowledgeBaseVersion.of(uzzDir), KnowledgeBaseVersion.of(content), replaced, removed, kept);
    }

    /**
     * Applies the plan. {@code version.md} is written last and only when
     * everything else succeeded, so a failed upgrade can be retried.
     */
    static Result upgrade(FileObject uzzDir, KnowledgeBaseContent content) throws IOException {
        Plan plan = plan(uzzDir, content);
        List<String> replaced = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (String path : plan.replaced()) {
            if (!path.equals(KnowledgeBaseVersion.FILE_NAME)) {
                write(uzzDir, content, path, replaced, failed);
            }
        }
        for (String path : plan.removed()) {
            try {
                uzzDir.getFileObject(path).delete();
                removed.add(path);
            } catch (IOException e) {
                failed.add(path + ": " + e.getMessage());
            }
        }
        if (failed.isEmpty() && plan.replaced().contains(KnowledgeBaseVersion.FILE_NAME)) {
            write(uzzDir, content, KnowledgeBaseVersion.FILE_NAME, replaced, failed);
        }
        return new Result(plan.bundled(), replaced, removed, plan.kept(), failed);
    }

    private static void write(FileObject uzzDir, KnowledgeBaseContent content, String path,
            List<String> done, List<String> failed) {
        try {
            byte[] bytes = content.read(path);
            FileObject file = FileUtil.createData(uzzDir, path);
            try (OutputStream out = file.getOutputStream()) {
                out.write(bytes);
            }
            done.add(path);
        } catch (IOException e) {
            failed.add(path + ": " + e.getMessage());
        }
    }
}
