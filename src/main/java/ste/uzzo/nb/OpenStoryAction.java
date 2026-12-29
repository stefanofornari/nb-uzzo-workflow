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

import java.awt.EventQueue;
import java.awt.event.ActionEvent;
import java.beans.BeanInfo;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractAction;
import org.openide.cookies.OpenCookie;
import org.openide.filesystems.FileObject;
import org.openide.nodes.Node;
import org.openide.util.NbBundle.Messages;
import org.openide.util.RequestProcessor;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryMarkdown;

/**
 * Opens a user story in the story editor. A story that cannot be read or parsed
 * is opened as markup, with a warning saying why.
 */
public final class OpenStoryAction extends AbstractAction {

    private static final Logger LOG = Logger.getLogger(OpenStoryAction.class.getName());

    private final Node node;
    private final FileObject file;

    @Messages({
        "OpenStoryAction.name=Open",
        "OpenStoryAction.failedTitle=User Story Editor",
        "# {0} - file name",
        "# {1} - reason",
        "OpenStoryAction.failed={0} cannot be shown in the story editor and is opened as markup: {1}"
    })
    public OpenStoryAction(Node node, FileObject file) {
        super(Bundle.OpenStoryAction_name());
        this.node = node;
        this.file = file;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (StoryEditorWindow.activate(file)) {
            return;
        }
        RequestProcessor.getDefault().post(this::open);
    }

    private void open() {
        try {
            UserStory story = new UserStoryMarkdown().parse(file.asText("UTF-8"));
            story.domain(StoryFiles.domain(file));
            EventQueue.invokeLater(() -> StoryEditorWindow.show(
                    file, story, node.getIcon(BeanInfo.ICON_COLOR_16x16)));
        } catch (IOException | IllegalArgumentException x) {
            LOG.log(Level.INFO, "Cannot show " + file.getPath() + " in the story editor", x);
            openAsMarkup();
            FxDialog.show(new KnowledgeBaseMessage(
                    KnowledgeBaseMessage.Type.WARNING,
                    Bundle.OpenStoryAction_failedTitle(),
                    Bundle.OpenStoryAction_failed(file.getNameExt(), x.getMessage())));
        }
    }

    private void openAsMarkup() {
        OpenCookie cookie = node.getLookup().lookup(OpenCookie.class);
        if (cookie != null) {
            cookie.open();
        }
    }
}
