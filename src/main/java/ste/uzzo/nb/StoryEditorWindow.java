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
import java.awt.Image;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javax.swing.UIManager;
import org.openide.filesystems.FileObject;
import org.openide.util.lookup.Lookups;
import org.openide.windows.Mode;
import org.openide.windows.TopComponent;
import org.openide.windows.WindowManager;
import ste.fx.control.userstory.UserStory;
import ste.fx.control.userstory.UserStoryEditor;

/**
 * Editor window showing one user story in a {@link UserStoryEditor}, read-only
 * for now, docked in the Uzzo deck. To be used on the Event Dispatch Thread.
 */
public final class StoryEditorWindow extends TopComponent {

    private final FileObject file;

    private StoryEditorWindow(FileObject file, UserStory story) {
        this.file = file;
        setName(file.getName());
        setDisplayName(file.getName());
        setToolTipText(file.getPath());
        setLayout(new BorderLayout());
        associateLookup(Lookups.singleton(file));

        boolean dark = UIManager.getBoolean("nb.dark.theme");  // Swing: read it before changing thread
        JFXPanel panel = new JFXPanel();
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
            editor.readOnly(true);
            editor.story(story);
            Scene scene = new Scene(editor);
            scene.setUserAgentStylesheet(FxDialog.stylesheet(dark));
            return scene;
        } finally {
            thread.setContextClassLoader(previous);
        }
    }
}
