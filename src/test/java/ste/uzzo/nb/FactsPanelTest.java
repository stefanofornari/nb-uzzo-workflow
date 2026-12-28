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

import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import static org.assertj.core.api.BDDAssertions.then;

@ExtendWith(ApplicationExtension.class)
class FactsPanelTest {

    @Start
    void start(Stage stage) {
        // JavaFX is started by TestFX; no stage needed
    }

    private static <T> T fx(java.util.concurrent.Callable<T> task) throws Exception {
        return WaitForAsyncUtils.asyncFx(task).get();
    }

    @Test
    void shows_the_proposed_facts_unchanged() throws Exception {
        ProjectFacts proposed = new ProjectFacts("App", "1.0", "Does things.", "https://x/y", "21");

        then(fx(() -> new FactsPanel(proposed).facts())).isEqualTo(proposed);
    }

    @Test
    void absent_facts_are_shown_empty_and_stay_absent() throws Exception {
        then(fx(() -> new FactsPanel(ProjectFacts.NONE).facts())).isEqualTo(ProjectFacts.NONE);
    }

    @Test
    void ok_returns_the_facts_and_cancel_returns_null() throws Exception {
        ProjectFacts proposed = new ProjectFacts("App", "1.0", null, null, null);

        Dialog<ProjectFacts> dialog = fx(() -> FactsPanel.dialog(proposed, false));

        then(dialog.getTitle()).isEqualTo("Initialize Uzzo Knowledge Base");
        then(dialog.getDialogPane().getButtonTypes()).containsExactly(ButtonType.OK, ButtonType.CANCEL);
        then(fx(() -> dialog.getResultConverter().call(ButtonType.OK))).isEqualTo(proposed);
        then(fx(() -> dialog.getResultConverter().call(ButtonType.CANCEL))).isNull();
    }
}
