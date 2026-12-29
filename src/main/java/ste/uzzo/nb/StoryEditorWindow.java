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

import java.awt.BorderLayout;
import java.awt.EventQueue;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javax.swing.UIManager;
import org.netbeans.spi.actions.AbstractSavable;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle.Messages;
import org.openide.util.RequestProcessor;
import org.openide.util.lookup.AbstractLookup;
import org.openide.util.lookup.InstanceContent;
import org.openide.windows.Mode;
import org.openide.windows.TopComponent;
import org.openide.windows.WindowManager;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryEditor;

/**
 * Editor window showing one user story in a {@link UserStoryEditor}, docked in
 * the Uzzo deck. Changes mark the window as modified and are saved like any
 * NetBeans editor (Ctrl+S, Save All, prompt on close). Domain and ID are
 * read-only. To be used on the Event Dispatch Thread.
 */
@Messages({
    "# {0} - file name",
    "StoryEditorWindow.closeQuestion={0} is modified. Save it?",
    "StoryEditorWindow.closeTitle=Close User Story",
    "StoryEditorWindow.save=Save",
    "StoryEditorWindow.discard=Discard",
    "StoryEditorWindow.cancel=Cancel",
    "StoryEditorWindow.saveFailedTitle=User Story Editor",
    "# {0} - file name",
    "# {1} - reason",
    "StoryEditorWindow.saveFailed={0} could not be saved: {1}"
})
public final class StoryEditorWindow extends TopComponent {

    private static final Logger LOG = Logger.getLogger(StoryEditorWindow.class.getName());

    private final FileObject file;
    private final UserStory story;
    private final InstanceContent content = new InstanceContent();
    private final JFXPanel panel;
    private StorySavable savable;

    private StoryEditorWindow(FileObject file, UserStory story) {
        this.file = file;
        this.story = story;
        setName(file.getName());
        setDisplayName(file.getName());
        setToolTipText(file.getPath());
        setLayout(new BorderLayout());
        content.add(file);
        associateLookup(new AbstractLookup(content));
        StorySaver.onChange(story, () -> EventQueue.invokeLater(this::modified));

        boolean dark = UIManager.getBoolean("nb.dark.theme");  // Swing: read it before changing thread
        panel = new JFXPanel();
        panel.setFocusable(true);
        // the embedded scene shows caret and focus only while the panel owns the Swing focus
        panel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent event) {
                panel.requestFocusInWindow();
            }
        });
        add(panel, BorderLayout.CENTER);
        Platform.setImplicitExit(false);
        Platform.runLater(() -> panel.setScene(scene(story, dark)));
    }

    /** Brings to front the editor of the file, if there is one. */
    public static boolean activate(FileObject file) {
        for (TopComponent tc : TopComponent.getRegistry().getOpened()) {
            if (tc instanceof StoryEditorWindow window && window.file.equals(file)) {
                window.requestActive();
                return true;
            }
        }
        return false;
    }

    /** @param icon the icon of the story node, shown on the editor tab */
    public static void show(FileObject file, UserStory story, Image icon) {
        if (activate(file)) {
            return;
        }
        StoryEditorWindow window = new StoryEditorWindow(file, story);
        window.setIcon(icon);
        Mode deck = WindowManager.getDefault().findMode(UzzoDeckHook.MODE_NAME);
        if (deck != null) {
            deck.dockInto(window);
        }
        window.open();
        window.requestActive();
    }

    /** Whether there are unsaved changes. */
    public boolean isModified() {
        return savable != null;
    }

    @Override
    protected void componentActivated() {
        super.componentActivated();
        panel.requestFocusInWindow();  // NetBeans focuses the TopComponent itself
    }

    @Override
    public boolean requestFocusInWindow() {
        return panel.requestFocusInWindow();
    }

    @Override
    public boolean canClose() {
        if (!isModified()) {
            return true;
        }
        Object save = Bundle.StoryEditorWindow_save();
        Object discard = Bundle.StoryEditorWindow_discard();
        Object cancel = Bundle.StoryEditorWindow_cancel();
        NotifyDescriptor question = new NotifyDescriptor(
                Bundle.StoryEditorWindow_closeQuestion(file.getNameExt()),
                Bundle.StoryEditorWindow_closeTitle(),
                NotifyDescriptor.YES_NO_CANCEL_OPTION, NotifyDescriptor.QUESTION_MESSAGE,
                new Object[] {save, discard, cancel}, save);
        Object answer = DialogDisplayer.getDefault().notify(question);
        if (save.equals(answer)) {
            try {
                savable.save();
                return true;
            } catch (IOException x) {
                return false;  // already reported
            }
        }
        if (discard.equals(answer)) {
            unmodified();
            return true;
        }
        return false;
    }

    @Override
    protected void componentClosed() {
        unmodified();
        super.componentClosed();
    }

    private void modified() {
        if (savable == null) {
            savable = new StorySavable();
            content.add(savable);
            setHtmlDisplayName("<html><b>" + file.getName() + "</b></html>");
        }
    }

    private void unmodified() {
        if (savable != null) {
            savable.forget();
            content.remove(savable);
            savable = null;
            setHtmlDisplayName(null);
        }
    }

    private void save() throws IOException {
        try {
            StorySaver.save(file, story);
        } catch (IOException x) {
            LOG.log(Level.INFO, "Cannot save " + file.getPath(), x);
            String reason = x.getMessage();
            RequestProcessor.getDefault().post(() -> FxDialog.show(new KnowledgeBaseMessage(
                    KnowledgeBaseMessage.Type.ERROR,
                    Bundle.StoryEditorWindow_saveFailedTitle(),
                    Bundle.StoryEditorWindow_saveFailed(file.getNameExt(), reason))));
            throw x;
        }
        EventQueue.invokeLater(() -> {
            if (savable != null) {
                content.remove(savable);
                savable = null;
                setHtmlDisplayName(null);
            }
        });
    }

    /** Makes the unsaved story visible to Ctrl+S, Save All and the IDE exit prompt. */
    private final class StorySavable extends AbstractSavable {

        private StorySavable() {
            register();
        }

        private void forget() {
            unregister();
        }

        @Override
        protected String findDisplayName() {
            return file.getNameExt();
        }

        @Override
        protected void handleSave() throws IOException {
            StoryEditorWindow.this.save();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof StorySavable that && that.window() == StoryEditorWindow.this;
        }

        @Override
        public int hashCode() {
            return file.hashCode();
        }

        private StoryEditorWindow window() {
            return StoryEditorWindow.this;
        }
    }

    @Override
    public int getPersistenceType() {
        return PERSISTENCE_NEVER;
    }

    private static Scene scene(UserStory story, boolean dark) {
        // FXML and Ikonli need the module classloader, as in SectionNode
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        thread.setContextClassLoader(StoryEditorWindow.class.getClassLoader());
        try {
            UserStoryEditor editor = new UserStoryEditor();
            editor.domainEditable(false);  // until editor/US-000018
            editor.story(story);
            Scene scene = new Scene(editor);
            scene.setUserAgentStylesheet(FxDialog.stylesheet(dark));
            return scene;
        } finally {
            thread.setContextClassLoader(previous);
        }
    }
}
