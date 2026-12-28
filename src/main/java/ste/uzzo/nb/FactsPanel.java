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
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import org.openide.util.NbBundle.Messages;

/**
 * Editable JavaFX view of the {@link ProjectFacts} proposed from the pom,
 * shown with {@link FxDialog} before the knowledge base is initialized.
 */
@Messages({
    "FactsPanel.title=Initialize Uzzo Knowledge Base",
    "FactsPanel.intro=Values read from pom.xml. Edit or clear them; empty values stay placeholders.",
    "FactsPanel.name=Name:",
    "FactsPanel.version=Version:",
    "FactsPanel.summary=Summary:",
    "FactsPanel.repository=Repository URL:",
    "FactsPanel.javaRelease=Java release:"
})
final class FactsPanel extends GridPane {

    private final TextField name = new TextField();
    private final TextField version = new TextField();
    private final TextField summary = new TextField();
    private final TextField repository = new TextField();
    private final TextField javaRelease = new TextField();

    /** To be created on the JavaFX thread. */
    FactsPanel(ProjectFacts proposed) {
        setHgap(8);
        setVgap(6);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setMinWidth(320);
        getColumnConstraints().addAll(new ColumnConstraints(), fields);
        add(new Label(Bundle.FactsPanel_intro()), 0, 0, 2, 1);
        row(1, Bundle.FactsPanel_name(), name, proposed.name());
        row(2, Bundle.FactsPanel_version(), version, proposed.version());
        row(3, Bundle.FactsPanel_summary(), summary, proposed.summary());
        row(4, Bundle.FactsPanel_repository(), repository, proposed.repository());
        row(5, Bundle.FactsPanel_javaRelease(), javaRelease, proposed.javaRelease());
    }

    private void row(int y, String label, TextField field, String value) {
        field.setText(value == null ? "" : value);
        addRow(y, new Label(label), field);
    }

    /** The facts as currently edited; empty fields are absent. */
    ProjectFacts facts() {
        return new ProjectFacts(name.getText(), version.getText(), summary.getText(),
                repository.getText(), javaRelease.getText());
    }

    /** The OK/Cancel dialog around the panel; to be created on the JavaFX thread. */
    static Dialog<ProjectFacts> dialog(ProjectFacts proposed, boolean dark) {
        FactsPanel panel = new FactsPanel(proposed);
        Dialog<ProjectFacts> dialog = new Dialog<>();
        dialog.setTitle(Bundle.FactsPanel_title());
        dialog.getDialogPane().setContent(panel);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == ButtonType.OK ? panel.facts() : null);
        FxDialog.style(dialog, dark);
        return dialog;
    }

    /** Shows the dialog and waits; returns the edited facts, or null when cancelled. */
    static ProjectFacts show(ProjectFacts proposed) {
        return FxDialog.show(dark -> dialog(proposed, dark), Bundle.FactsPanel_title());
    }
}
