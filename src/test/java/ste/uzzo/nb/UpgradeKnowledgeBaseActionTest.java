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
import java.util.Arrays;
import java.util.Map;
import javax.swing.Action;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openide.NotifyDescriptor;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

import static org.assertj.core.api.BDDAssertions.then;

class UpgradeKnowledgeBaseActionTest {

    @TempDir
    Path tempDir;

    private static final KnowledgeBaseContent BUNDLE = new KnowledgeBaseInitializerTest.StubContent(Map.of(
            "version.md", "**Version**: 0.0.3\n",
            "skills/kb/SKILL.md", "kb 0.0.3"));

    private FileObject uzz(String version) throws IOException {
        Path uzz = Files.createDirectories(tempDir.resolve("uzz"));
        if (version != null) {
            Files.writeString(uzz.resolve("version.md"), "**Version**: " + version + "\n");
        }
        return FileUtil.toFileObject(uzz.toFile());
    }

    @Test
    void has_the_upgrade_name_and_the_lamp_icon() throws IOException {
        UpgradeKnowledgeBaseAction action = new UpgradeKnowledgeBaseAction(uzz("0.0.2"), BUNDLE);

        then(action.getValue(Action.NAME)).isEqualTo("Upgrade Knowledge Base");
        then(action.getValue(Action.SMALL_ICON)).isNotNull();
        then(action.getPopupPresenter().getIcon()).isNotNull();
    }

    @Test
    void the_knowledge_base_node_offers_it() throws IOException {
        UzzoKnowledgeBaseNode node = new UzzoKnowledgeBaseNode(uzz("0.0.2"));

        then(Arrays.stream(node.getActions(false)).map(a -> a == null ? null : a.getValue(Action.NAME)))
                .contains("Upgrade Knowledge Base");
    }

    @Test
    void is_enabled_on_an_older_or_unversioned_knowledge_base() throws IOException {
        then(new UpgradeKnowledgeBaseAction(uzz(null), BUNDLE).isEnabled()).isTrue();
        then(new UpgradeKnowledgeBaseAction(uzz("0.0.2"), BUNDLE).isEnabled()).isTrue();
    }

    @Test
    void is_disabled_when_up_to_date_or_newer() throws IOException {
        then(new UpgradeKnowledgeBaseAction(uzz("0.0.3"), BUNDLE).isEnabled()).isFalse();
        then(new UpgradeKnowledgeBaseAction(uzz("0.0.4"), BUNDLE).isEnabled()).isFalse();
    }

    @Test
    void popup_item_follows_the_enabled_state() throws IOException {
        then(new UpgradeKnowledgeBaseAction(uzz("0.0.3"), BUNDLE).getPopupPresenter().isEnabled()).isFalse();
    }

    @Test
    void confirmation_shows_the_version_change_and_the_files() throws IOException {
        UpgradeKnowledgeBaseAction action = new UpgradeKnowledgeBaseAction(uzz("0.0.2"), BUNDLE);

        NotifyDescriptor confirmation = action.confirmation(action.plan());

        then(confirmation.getMessage().toString())
                .contains("v0.0.2 → v0.0.3").contains("skills/kb/SKILL.md").contains("version.md");
        then(tempDir.resolve("uzz/version.md")).hasContent("**Version**: 0.0.2\n");
    }

    @Test
    void confirmation_shows_unknown_for_an_unversioned_knowledge_base() throws IOException {
        UpgradeKnowledgeBaseAction action = new UpgradeKnowledgeBaseAction(uzz(null), BUNDLE);

        then(action.confirmation(action.plan()).getMessage().toString()).contains("version unknown → v0.0.3");
    }

    @Test
    void upgrade_writes_the_bundle_and_disables_the_action() throws IOException {
        UpgradeKnowledgeBaseAction action = new UpgradeKnowledgeBaseAction(uzz("0.0.2"), BUNDLE);

        KnowledgeBaseUpgrader.Result result = action.upgrade();

        then(result.failed()).isEmpty();
        then(tempDir.resolve("uzz/version.md")).hasContent("**Version**: 0.0.3\n");
        then(action.isEnabled()).isFalse();
    }

    @Test
    void success_is_a_short_notification_without_the_file_list() {
        KnowledgeBaseUpgrader.Result result = new KnowledgeBaseUpgrader.Result("0.0.3",
                java.util.List.of("skills/kb/SKILL.md", "version.md"), java.util.List.of(), java.util.List.of(), java.util.List.of());

        then(UpgradeKnowledgeBaseAction.success(result))
                .isEqualTo("The knowledge base was upgraded to v0.0.3.")
                .doesNotContain("skills/kb/SKILL.md");
    }

    @Test
    void failure_is_a_warning_listing_the_failed_files() {
        KnowledgeBaseUpgrader.Result result = new KnowledgeBaseUpgrader.Result("0.0.3",
                java.util.List.of("skills/kb/SKILL.md"), java.util.List.of(), java.util.List.of(),
                java.util.List.of("skills/code/SKILL.md: missing"));

        NotifyDescriptor report = UpgradeKnowledgeBaseAction.failure(result);

        then(report.getMessageType()).isEqualTo(NotifyDescriptor.WARNING_MESSAGE);
        then(report.getMessage().toString()).contains("skills/code/SKILL.md: missing").doesNotContain("skills/kb/SKILL.md");
    }
}
