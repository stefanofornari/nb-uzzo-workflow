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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

import static org.assertj.core.api.BDDAssertions.then;

class KnowledgeBaseUpgraderTest {

    @TempDir
    Path tempDir;

    private Path uzz;

    @BeforeEach
    void setUp() throws IOException {
        uzz = Files.createDirectories(tempDir.resolve("uzz"));
    }

    private static KnowledgeBaseContent bundle(String version) {
        return new KnowledgeBaseInitializerTest.StubContent(Map.of(
                "version.md", "**Version**: " + version + "\n",
                "skills/kb/SKILL.md", "kb " + version,
                "skills/kb/references/search.md", "search " + version,
                "skills/code/SKILL.md", "code " + version));
    }

    private FileObject uzzDir() {
        return FileUtil.toFileObject(uzz.toFile());
    }

    private Path write(String path, String text) throws IOException {
        Path file = uzz.resolve(path);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, text);
    }

    @Test
    void an_older_knowledge_base_can_be_upgraded() throws IOException {
        write("version.md", "**Version**: 0.0.2\n");

        KnowledgeBaseUpgrader.Plan plan = KnowledgeBaseUpgrader.plan(uzzDir(), bundle("0.0.3"));

        then(plan.installed()).isEqualTo("0.0.2");
        then(plan.bundled()).isEqualTo("0.0.3");
        then(plan.available()).isTrue();
    }

    @Test
    void a_knowledge_base_without_version_can_be_upgraded() throws IOException {
        KnowledgeBaseUpgrader.Plan plan = KnowledgeBaseUpgrader.plan(uzzDir(), bundle("0.0.3"));

        then(plan.installed()).isNull();
        then(plan.available()).isTrue();
    }

    @Test
    void an_up_to_date_or_newer_knowledge_base_cannot_be_upgraded() throws IOException {
        write("version.md", "**Version**: 0.0.3\n");
        then(KnowledgeBaseUpgrader.plan(uzzDir(), bundle("0.0.3")).available()).isFalse();

        write("version.md", "**Version**: 0.0.4\n");
        then(KnowledgeBaseUpgrader.plan(uzzDir(), bundle("0.0.3")).available()).isFalse();
    }

    @Test
    void versions_are_compared_numerically() throws IOException {
        write("version.md", "**Version**: 0.0.9\n");

        then(KnowledgeBaseUpgrader.plan(uzzDir(), bundle("0.0.10")).available()).isTrue();
    }

    @Test
    void a_bundle_without_version_never_upgrades() throws IOException {
        KnowledgeBaseContent content = new KnowledgeBaseInitializerTest.StubContent(Map.of("skills/kb/SKILL.md", "kb"));

        then(KnowledgeBaseUpgrader.plan(uzzDir(), content).available()).isFalse();
    }

    @Test
    void plan_lists_replaced_removed_and_kept_items() throws IOException {
        write("skills/kb/old.md", "obsolete");
        write("skills/my-skill/SKILL.md", "mine");

        KnowledgeBaseUpgrader.Plan plan = KnowledgeBaseUpgrader.plan(uzzDir(), bundle("0.0.3"));

        then(plan.replaced()).containsExactly(
                "skills/code/SKILL.md", "skills/kb/SKILL.md", "skills/kb/references/search.md", "version.md");
        then(plan.removed()).containsExactly("skills/kb/old.md");
        then(plan.kept()).containsExactly("skills/my-skill/");
    }

    @Test
    void upgrade_replaces_bundled_skills_and_version_only() throws IOException {
        write("version.md", "**Version**: 0.0.2\n");
        write("skills/kb/SKILL.md", "kb 0.0.2");
        Path obsolete = write("skills/kb/old.md", "obsolete");
        Path mine = write("skills/my-skill/SKILL.md", "mine");
        Path story = write("stories/scope.md", "my scope");
        Path overview = write("project/overview.md", "my project");
        Path library = write("library/notes.md", "my notes");

        KnowledgeBaseUpgrader.Result result = KnowledgeBaseUpgrader.upgrade(uzzDir(), bundle("0.0.3"));

        then(uzz.resolve("skills/kb/SKILL.md")).hasContent("kb 0.0.3");
        then(uzz.resolve("skills/kb/references/search.md")).hasContent("search 0.0.3");
        then(uzz.resolve("skills/code/SKILL.md")).hasContent("code 0.0.3");
        then(uzz.resolve("version.md")).hasContent("**Version**: 0.0.3\n");
        then(obsolete).doesNotExist();
        then(mine).hasContent("mine");
        then(story).hasContent("my scope");
        then(overview).hasContent("my project");
        then(library).hasContent("my notes");
        then(result.failed()).isEmpty();
        then(result.replaced()).contains("skills/kb/SKILL.md", "version.md");
        then(result.removed()).containsExactly("skills/kb/old.md");
        then(result.kept()).containsExactly("skills/my-skill/");
        then(KnowledgeBaseUpgrader.plan(uzzDir(), bundle("0.0.3")).available()).isFalse();
    }

    @Test
    void a_failure_is_reported_and_the_version_is_not_updated() throws IOException {
        write("version.md", "**Version**: 0.0.2\n");
        Map<String, String> files = new HashMap<>(Map.of(
                "version.md", "**Version**: 0.0.3\n",
                "skills/kb/SKILL.md", "kb 0.0.3"));
        KnowledgeBaseContent broken = new KnowledgeBaseInitializerTest.StubContent(files) {
            @Override
            public java.util.List<String> paths() {
                return java.util.List.of("skills/code/SKILL.md", "skills/kb/SKILL.md", "version.md");
            }
        };

        KnowledgeBaseUpgrader.Result result = KnowledgeBaseUpgrader.upgrade(uzzDir(), broken);

        then(result.failed()).hasSize(1).first().asString().startsWith("skills/code/SKILL.md");
        then(uzz.resolve("skills/kb/SKILL.md")).hasContent("kb 0.0.3");
        then(uzz.resolve("version.md")).hasContent("**Version**: 0.0.2\n");
    }
}
