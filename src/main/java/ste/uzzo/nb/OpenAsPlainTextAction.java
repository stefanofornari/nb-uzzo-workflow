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
import javax.swing.AbstractAction;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle.Messages;

/** Opens the raw content of a user story in a plain text editor. */
public final class OpenAsPlainTextAction extends AbstractAction {

    private final FileObject file;

    @Messages("OpenAsPlainTextAction.name=Open as plain text")
    public OpenAsPlainTextAction(FileObject file) {
        super(Bundle.OpenAsPlainTextAction_name());
        this.file = file;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        PlainTextEditorSupport.of(file).open();
    }
}
