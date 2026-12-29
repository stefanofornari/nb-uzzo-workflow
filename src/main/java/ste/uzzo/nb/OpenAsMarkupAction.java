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
import org.openide.cookies.OpenCookie;
import org.openide.nodes.Node;
import org.openide.util.NbBundle.Messages;

/** Opens a user story with the editor registered for markdown files. */
public final class OpenAsMarkupAction extends AbstractAction {

    private final Node node;

    @Messages("OpenAsMarkupAction.name=Open as Markup")
    public OpenAsMarkupAction(Node node) {
        super(Bundle.OpenAsMarkupAction_name());
        this.node = node;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        open(node);
    }

    /** Opens the node with its own open cookie, if it has one. */
    public static void open(Node node) {
        OpenCookie cookie = node.getLookup().lookup(OpenCookie.class);
        if (cookie != null) {
            cookie.open();
        }
    }
}
