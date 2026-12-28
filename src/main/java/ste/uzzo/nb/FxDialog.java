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

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.Theme;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javax.swing.UIManager;

/**
 * Shows a {@link KnowledgeBaseMessage} as a JavaFX dialog styled with the
 * AtlantaFX Nord theme of the JavaFX Toolkit, light or dark following the IDE.
 * The text scrolls when it does not fit {@link #MAX_CONTENT_HEIGHT} or
 * {@link #MAX_CONTENT_WIDTH}, so long file lists do not make the dialog taller
 * than the screen.
 */
final class FxDialog {

    private static final Logger LOG = Logger.getLogger(FxDialog.class.getName());

    static final double MAX_CONTENT_HEIGHT = 360;
    static final double MAX_CONTENT_WIDTH = 640;

    private FxDialog() {
    }

    /**
     * Shows the message and waits for the user. Must not be called on the
     * JavaFX thread nor on the Event Dispatch Thread.
     *
     * @return true when the user pressed OK
     */
    static boolean show(KnowledgeBaseMessage message) {
        return ButtonType.OK.equals(show(dark -> dialog(message, dark),
                "'" + message.title() + "': " + message.text()));
    }

    /**
     * Builds a dialog on the JavaFX thread with the given factory (which
     * receives whether the IDE is dark), shows it and waits for the user.
     * Must not be called on the JavaFX thread nor on the Event Dispatch Thread.
     *
     * @return the dialog result, or null when closed without one or it could not be shown
     */
    static <T> T show(Function<Boolean, Dialog<T>> factory, String what) {
        boolean dark = UIManager.getBoolean("nb.dark.theme");  // Swing: read it before changing thread
        CompletableFuture<T> answer = new CompletableFuture<>();
        try {
            ensureJavaFXStarted();
            Platform.runLater(() -> {
                try {
                    Dialog<T> dialog = factory.apply(dark);
                    // the IDE window is Swing and cannot own the dialog: keep it in sight
                    ((Stage) dialog.getDialogPane().getScene().getWindow()).setAlwaysOnTop(true);
                    answer.complete(dialog.showAndWait().orElse(null));
                } catch (Throwable x) {
                    answer.completeExceptionally(x);
                }
            });
            return answer.join();
        } catch (RuntimeException x) {
            LOG.log(Level.WARNING, "Could not show " + what, x);
            return null;
        }
    }

    /** Applies the IDE-matching AtlantaFX theme to this dialog only. */
    static void style(Dialog<?> dialog, boolean dark) {
        // only this dialog: the application stylesheet is shared by all plugins
        dialog.getDialogPane().getScene().setUserAgentStylesheet(stylesheet(dark));
    }

    /** The dialog for the message; to be called on the JavaFX thread. */
    static Alert dialog(KnowledgeBaseMessage message, boolean dark) {
        Alert dialog = switch (message.type()) {
            case CONFIRMATION -> new Alert(Alert.AlertType.CONFIRMATION, null, ButtonType.OK, ButtonType.CANCEL);
            case WARNING -> new Alert(Alert.AlertType.WARNING, null, ButtonType.OK);
            case ERROR -> new Alert(Alert.AlertType.ERROR, null, ButtonType.OK);
            case INFORMATION -> new Alert(Alert.AlertType.INFORMATION, null, ButtonType.OK);
        };
        dialog.setTitle(message.title());
        dialog.setHeaderText(null);
        dialog.setGraphic(new ImageView(lamp()));

        Label text = new Label(message.text());
        text.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        ScrollPane scroll = new ScrollPane(text) {
            // the dialog pane sizes from the preferred size: cap it, not only the maximum
            @Override
            protected double computePrefHeight(double width) {
                return Math.min(super.computePrefHeight(width), MAX_CONTENT_HEIGHT);
            }

            @Override
            protected double computePrefWidth(double height) {
                return Math.min(super.computePrefWidth(height), MAX_CONTENT_WIDTH);
            }
        };
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("edge-to-edge");
        dialog.getDialogPane().setContent(scroll);
        dialog.setResizable(true);

        style(dialog, dark);
        return dialog;
    }

    /** The lamp logo shown in place of the standard alert icons. */
    static Image lamp() {
        return new Image(FxDialog.class.getResource(UpdateCenterSetup.LOGO_RESOURCE).toExternalForm());
    }

    private static String stylesheet(boolean dark) {
        Theme theme = dark ? new NordDark() : new NordLight();
        // resolved here: JavaFX may not see the classes of this module
        return theme.getClass().getResource(theme.getUserAgentStylesheet()).toExternalForm();
    }

    /** The toolkit may not have started JavaFX yet (e.g. just installed). */
    private static void ensureJavaFXStarted() {
        try {
            Platform.startup(() -> {});
            Platform.setImplicitExit(false);
        } catch (IllegalStateException alreadyStarted) {
            // already running
        }
    }
}
