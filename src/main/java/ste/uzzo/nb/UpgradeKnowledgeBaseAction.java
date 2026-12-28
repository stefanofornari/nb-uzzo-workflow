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

import java.awt.event.ActionEvent;
import java.io.IOException;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.JMenuItem;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.awt.NotificationDisplayer;
import org.openide.filesystems.FileObject;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle.Messages;
import org.openide.util.RequestProcessor;
import org.openide.util.actions.Presenter;

/**
 * Upgrades the knowledge base to the version bundled with the module, offered
 * on the Uzzo Knowledge Base node. Disabled when the knowledge base is already
 * at the bundled version or newer; asks for confirmation before writing.
 */
@Messages({
    "UpgradeKnowledgeBaseAction.name=Upgrade Knowledge Base",
    "UpgradeKnowledgeBaseAction.title=Upgrade Knowledge Base",
    "# {0} - installed version, {1} - bundled version",
    "UpgradeKnowledgeBaseAction.confirm=Upgrade the knowledge base {0} → {1}?",
    "UpgradeKnowledgeBaseAction.replaced=Files to replace:",
    "UpgradeKnowledgeBaseAction.removed=Files to remove (no longer shipped):",
    "UpgradeKnowledgeBaseAction.kept=Kept unchanged:",
    "UpgradeKnowledgeBaseAction.articles=Articles in library, project and stories are not changed.",
    "# {0} - bundled version",
    "UpgradeKnowledgeBaseAction.done=The knowledge base was upgraded to {0}.",
    "UpgradeKnowledgeBaseAction.incomplete=The upgrade is incomplete; the version was not updated and the upgrade can be retried.",
    "UpgradeKnowledgeBaseAction.failed=Failed:",
    "UpgradeKnowledgeBaseAction.unknown=version unknown"
})
final class UpgradeKnowledgeBaseAction extends AbstractAction implements Presenter.Popup {

    private final FileObject uzzDir;
    private final KnowledgeBaseContent content;

    UpgradeKnowledgeBaseAction(FileObject uzzDir) {
        this(uzzDir, ClasspathKnowledgeBaseContent.of(UpgradeKnowledgeBaseAction.class.getClassLoader()));
    }

    UpgradeKnowledgeBaseAction(FileObject uzzDir, KnowledgeBaseContent content) {
        super(Bundle.UpgradeKnowledgeBaseAction_name());
        putValue("iconBase", InitializeKnowledgeBaseAction.ICON);
        putValue(SMALL_ICON, ImageUtilities.loadImageIcon(InitializeKnowledgeBaseAction.ICON, false));
        this.uzzDir = uzzDir;
        this.content = content;
    }

    /** Evaluated whenever the menu is built, so it follows the current {@code version.md}. */
    @Override
    public boolean isEnabled() {
        String installed = KnowledgeBaseVersion.of(uzzDir);
        String bundled = KnowledgeBaseVersion.of(content);
        return bundled != null && KnowledgeBaseVersion.compare(installed, bundled) < 0;
    }

    @Override
    public JMenuItem getPopupPresenter() {
        JMenuItem item = new JMenuItem(this);
        item.setEnabled(isEnabled());
        return item;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        RequestProcessor.getDefault().post(() -> {
            DialogDisplayer dialogs = DialogDisplayer.getDefault();
            try {
                NotifyDescriptor confirmation = confirmation(plan());
                if (dialogs.notify(confirmation) == NotifyDescriptor.OK_OPTION) {
                    KnowledgeBaseUpgrader.Result result = upgrade();
                    if (result.failed().isEmpty()) {
                        // the user has just confirmed the file list: a notification is enough
                        NotificationDisplayer.getDefault().notify(Bundle.UpgradeKnowledgeBaseAction_title(),
                                ImageUtilities.loadImageIcon(InitializeKnowledgeBaseAction.ICON, false),
                                success(result), null);
                    } else {
                        dialogs.notify(failure(result));
                    }
                }
            } catch (IOException e) {
                dialogs.notify(OutcomeReport.failure(e));
            }
        });
    }

    KnowledgeBaseUpgrader.Plan plan() throws IOException {
        return KnowledgeBaseUpgrader.plan(uzzDir, content);
    }

    NotifyDescriptor confirmation(KnowledgeBaseUpgrader.Plan plan) {
        StringBuilder text = new StringBuilder(Bundle.UpgradeKnowledgeBaseAction_confirm(
                label(plan.installed()), label(plan.bundled())));
        section(text, Bundle.UpgradeKnowledgeBaseAction_replaced(), plan.replaced());
        section(text, Bundle.UpgradeKnowledgeBaseAction_removed(), plan.removed());
        section(text, Bundle.UpgradeKnowledgeBaseAction_kept(), plan.kept());
        text.append("\n\n").append(Bundle.UpgradeKnowledgeBaseAction_articles());
        return new NotifyDescriptor.Confirmation(text.toString(), Bundle.UpgradeKnowledgeBaseAction_title(),
                NotifyDescriptor.OK_CANCEL_OPTION, NotifyDescriptor.QUESTION_MESSAGE);
    }

    /** Upgrades the knowledge base and refreshes its tree. */
    KnowledgeBaseUpgrader.Result upgrade() throws IOException {
        KnowledgeBaseUpgrader.Result result = KnowledgeBaseUpgrader.upgrade(uzzDir, content);
        RefreshKnowledgeBaseAction.refreshRecursively(uzzDir);
        return result;
    }

    /** One-line notification text for a successful upgrade. */
    static String success(KnowledgeBaseUpgrader.Result result) {
        return Bundle.UpgradeKnowledgeBaseAction_done(label(result.version()));
    }

    /** Warning dialog listing what failed, so the user knows what to fix before retrying. */
    static NotifyDescriptor failure(KnowledgeBaseUpgrader.Result result) {
        StringBuilder text = new StringBuilder(Bundle.UpgradeKnowledgeBaseAction_incomplete());
        section(text, Bundle.UpgradeKnowledgeBaseAction_failed(), result.failed());
        return new NotifyDescriptor.Message(text.toString(), NotifyDescriptor.WARNING_MESSAGE);
    }

    private static String label(String version) {
        return version == null ? Bundle.UpgradeKnowledgeBaseAction_unknown() : "v" + version;
    }

    private static void section(StringBuilder text, String title, List<String> items) {
        if (!items.isEmpty()) {
            text.append("\n\n").append(title);
            items.forEach(item -> text.append("\n  ").append(item));
        }
    }
}
