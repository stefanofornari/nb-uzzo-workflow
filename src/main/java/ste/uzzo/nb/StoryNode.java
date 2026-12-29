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

import java.awt.Image;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Action;
import org.openide.filesystems.FileObject;
import org.openide.nodes.FilterNode;
import org.openide.nodes.Node;

/**
 * A user story file: has the stories icon, opens in the story editor and offers
 * "Open as Markup" and "Open as plain text" in place of the generic "Open".
 */
public final class StoryNode extends FilterNode {

    private final Action open;
    private static final String GENERIC_OPEN = "org.openide.actions.OpenAction";

    private final Action markup;
    private final Action plainText;
    private final Image icon = SectionNode.storiesIcon();

    public StoryNode(Node original, FileObject file) {
        super(original);
        this.open = new OpenStoryAction(original, file);
        this.markup = new OpenAsMarkupAction(original);
        this.plainText = new OpenAsPlainTextAction(file);
    }

    @Override
    public Image getIcon(int type) {
        return icon;
    }

    @Override
    public Image getOpenedIcon(int type) {
        return icon;
    }

    @Override
    public Action getPreferredAction() {
        return open;
    }

    @Override
    public Action[] getActions(boolean context) {
        List<Action> actions = new ArrayList<>(List.of(open, markup, plainText));
        for (Action action : super.getActions(context)) {
            if (action == null || !action.getClass().getName().equals(GENERIC_OPEN)) {
                actions.add(action);
            }
        }
        return actions.toArray(Action[]::new);
    }
}
