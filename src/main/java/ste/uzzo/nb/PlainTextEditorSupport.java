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

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.beans.VetoableChangeListener;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Date;
import java.util.Map;
import java.util.WeakHashMap;
import org.openide.filesystems.FileLock;
import org.openide.filesystems.FileObject;
import org.openide.loaders.DataObject;
import org.openide.loaders.DataObjectNotFoundException;
import org.openide.text.CloneableEditor;
import org.openide.text.CloneableEditorSupport;
import org.openide.util.NbBundle.Messages;
import org.openide.windows.CloneableOpenSupport;
import org.openide.windows.CloneableTopComponent;

/**
 * Edits a file as plain text, whatever editor is registered for its type.
 * One support per file, so opening it twice activates the same editor.
 */
public final class PlainTextEditorSupport extends CloneableEditorSupport {

    public static final String MIME_TYPE = "text/plain";

    private static final Map<FileObject, PlainTextEditorSupport> SUPPORTS = new WeakHashMap<>();

    private final FileObject file;

    private PlainTextEditorSupport(FileObject file) {
        this(new FileEnv(file), file);
    }

    private PlainTextEditorSupport(FileEnv env, FileObject file) {
        super(env);
        env.support = this;
        this.file = file;
        setMIMEType(MIME_TYPE);
    }

    /** The support of the given file, created on first use. */
    public static synchronized PlainTextEditorSupport of(FileObject file) {
        return SUPPORTS.computeIfAbsent(file, PlainTextEditorSupport::new);
    }

    @Override
    protected CloneableEditor createCloneableEditor() {
        CloneableEditor editor = super.createCloneableEditor();
        try {
            // the data object lets the Uzzo deck hook find the file and dock the editor
            editor.setActivatedNodes(new org.openide.nodes.Node[]{DataObject.find(file).getNodeDelegate()});
        } catch (DataObjectNotFoundException x) {
            // no node: the editor works anyway, it just stays in the default deck
        }
        return editor;
    }

    @Override
    protected boolean asynchronousOpen() {
        return true;
    }

    @Messages({
        "# {0} - file name",
        "PlainTextEditorSupport.opening=Opening {0} as plain text...",
        "# {0} - file name",
        "PlainTextEditorSupport.save=Do you want to save the changes to {0}?",
        "# {0} - file name",
        "PlainTextEditorSupport.name={0} (plain text)",
        "# {0} - file name",
        "PlainTextEditorSupport.modified={0} (plain text) *"
    })
    @Override
    protected String messageOpening() {
        return Bundle.PlainTextEditorSupport_opening(file.getNameExt());
    }

    @Override
    protected String messageOpened() {
        return null;
    }

    @Override
    protected String messageSave() {
        return Bundle.PlainTextEditorSupport_save(file.getNameExt());
    }

    @Override
    protected String messageName() {
        return isModified()
                ? Bundle.PlainTextEditorSupport_modified(file.getNameExt())
                : Bundle.PlainTextEditorSupport_name(file.getNameExt());
    }

    @Override
    protected String messageToolTip() {
        return file.getPath();
    }

    /** Reads and writes the file and tracks its modified state. */
    private static final class FileEnv implements CloneableEditorSupport.Env {

        private static final long serialVersionUID = 1L;

        private final transient FileObject file;
        private final transient PropertyChangeSupport changes = new PropertyChangeSupport(this);
        private transient PlainTextEditorSupport support;
        private transient boolean modified;

        private FileEnv(FileObject file) {
            this.file = file;
        }

        @Override
        public InputStream inputStream() throws IOException {
            return file.getInputStream();
        }

        @Override
        public OutputStream outputStream() throws IOException {
            FileLock lock = file.lock();
            OutputStream out = file.getOutputStream(lock);
            return new java.io.FilterOutputStream(out) {
                @Override
                public void close() throws IOException {
                    try {
                        super.close();
                    } finally {
                        lock.releaseLock();
                    }
                }
            };
        }

        @Override
        public Date getTime() {
            return file.lastModified();
        }

        @Override
        public String getMimeType() {
            return MIME_TYPE;
        }

        @Override
        public void addPropertyChangeListener(PropertyChangeListener l) {
            changes.addPropertyChangeListener(l);
        }

        @Override
        public void removePropertyChangeListener(PropertyChangeListener l) {
            changes.removePropertyChangeListener(l);
        }

        @Override
        public void addVetoableChangeListener(VetoableChangeListener l) {
        }

        @Override
        public void removeVetoableChangeListener(VetoableChangeListener l) {
        }

        @Override
        public boolean isValid() {
            return file.isValid();
        }

        @Override
        public boolean isModified() {
            return modified;
        }

        @Override
        public void markModified() throws IOException {
            modified = true;
            changes.firePropertyChange(PROP_MODIFIED, false, true);
        }

        @Override
        public void unmarkModified() {
            modified = false;
            changes.firePropertyChange(PROP_MODIFIED, true, false);
        }

        @Override
        public CloneableOpenSupport findCloneableOpenSupport() {
            return support;
        }
    }
}
