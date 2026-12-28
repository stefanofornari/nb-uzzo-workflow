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

import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;
import ste.uzzo.nb.KnowledgeBaseMessage.Type;

import static org.assertj.core.api.BDDAssertions.then;

@ExtendWith(ApplicationExtension.class)
class FxDialogTest {

    @Start
    void start(Stage stage) {
        // JavaFX is started by TestFX; no stage needed
    }

    private static Alert dialog(KnowledgeBaseMessage message) throws Exception {
        return WaitForAsyncUtils.asyncFx(() -> {
            Alert dialog = FxDialog.dialog(message, false);
            dialog.getDialogPane().applyCss();
            dialog.getDialogPane().layout();
            return dialog;
        }).get();
    }

    private static ScrollPane scroll(Alert dialog) {
        return (ScrollPane) dialog.getDialogPane().getContent();
    }

    @Test
    void a_confirmation_asks_ok_or_cancel_with_title_and_text() throws Exception {
        Alert dialog = dialog(new KnowledgeBaseMessage(Type.CONFIRMATION, "Upgrade Knowledge Base", "v0.0.2 → v0.0.3?"));

        then(dialog.getAlertType()).isEqualTo(Alert.AlertType.CONFIRMATION);
        then(dialog.getButtonTypes()).containsExactly(ButtonType.OK, ButtonType.CANCEL);
        then(dialog.getTitle()).isEqualTo("Upgrade Knowledge Base");
        then(((Label) scroll(dialog).getContent()).getText()).isEqualTo("v0.0.2 → v0.0.3?");
    }

    @Test
    void messages_only_offer_ok() throws Exception {
        then(dialog(new KnowledgeBaseMessage(Type.WARNING, "t", "x")).getAlertType()).isEqualTo(Alert.AlertType.WARNING);
        then(dialog(new KnowledgeBaseMessage(Type.ERROR, "t", "x")).getAlertType()).isEqualTo(Alert.AlertType.ERROR);
        Alert info = dialog(new KnowledgeBaseMessage(Type.INFORMATION, "t", "x"));
        then(info.getAlertType()).isEqualTo(Alert.AlertType.INFORMATION);
        then(info.getButtonTypes()).containsExactly(ButtonType.OK);
    }

    @Test
    void every_message_shows_the_lamp_instead_of_the_standard_icon() throws Exception {
        for (Type type : Type.values()) {
            Alert dialog = dialog(new KnowledgeBaseMessage(type, "t", "x"));

            then(dialog.getGraphic()).isInstanceOf(ImageView.class);
            Image lamp = ((ImageView) dialog.getGraphic()).getImage();
            then(lamp.getUrl()).endsWith("lamp-128x64.png");
            then(lamp.getWidth()).isEqualTo(128);
            then(lamp.getHeight()).isEqualTo(64);
        }
    }

    @Test
    void a_short_text_is_not_padded_to_the_maximum_height() throws Exception {
        then(WaitForAsyncUtils.asyncFx(() -> scroll(FxDialog.dialog(
                new KnowledgeBaseMessage(Type.INFORMATION, "t", "one line"), false)).prefHeight(-1)).get())
                .isLessThan(FxDialog.MAX_CONTENT_HEIGHT);
    }

    @Test
    void a_long_file_list_scrolls_instead_of_growing_the_dialog() throws Exception {
        String files = IntStream.range(0, 300).mapToObj(i -> "  skills/kb/references/file-" + i + ".md")
                .collect(Collectors.joining("\n"));

        Alert dialog = dialog(new KnowledgeBaseMessage(Type.CONFIRMATION, "t", "Files to replace:\n" + files));

        double pref = WaitForAsyncUtils.asyncFx(() -> scroll(dialog).prefHeight(-1)).get();
        double pane = WaitForAsyncUtils.asyncFx(() -> dialog.getDialogPane().prefHeight(-1)).get();
        then(pref).isEqualTo(FxDialog.MAX_CONTENT_HEIGHT);
        then(pane).isLessThan(FxDialog.MAX_CONTENT_HEIGHT + 200);
    }
}
