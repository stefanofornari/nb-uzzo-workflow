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

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import static org.assertj.core.api.BDDAssertions.then;

/**
 * Guards the module metadata shown in the Plugins dialog and on the plugin
 * portal. The long description is an HTML fragment (no {@code <html>} wrapper,
 * which the Plugins dialog adds itself), while the short description must stay
 * plain text because it is used in the plugin list.
 */
class ModuleDescriptionTest {

    @Test
    void manifest_sets_a_plain_text_short_description() throws Exception {
        String manifest = Files.readString(Path.of("src/main/nbm/manifest.mf"));

        then(manifest).contains(
                "OpenIDE-Module-Short-Description: "
                + "Brings the Uzzo Workflow and Knowledge Base into NetBeans projects.");
    }

    @Test
    void pom_long_description_is_an_html_fragment() throws Exception {
        Document pom = parsePom();
        String description = pom.getElementsByTagName("description").item(0).getTextContent().trim();

        // the Plugins dialog adds its own <html> prefix; a nested <html> is malformed
        then(description).startsWith("<p>").doesNotContain("<html>", "</html>");
        then(description).contains("<ol>", "<li>");
    }

    @Test
    void long_description_renders_without_warnings_in_the_plugins_dialog() throws Exception {
        String description = parsePom().getElementsByTagName("description").item(0).getTextContent().trim();
        java.util.List<java.util.logging.LogRecord> warnings = new java.util.ArrayList<>();
        java.util.logging.Logger logger = java.util.logging.Logger.getLogger(org.openide.awt.HtmlRenderer.class.getName());
        java.util.logging.Handler handler = new java.util.logging.Handler() {
            @Override public void publish(java.util.logging.LogRecord r) { warnings.add(r); }
            @Override public void flush() { }
            @Override public void close() { }
        };
        logger.addHandler(handler);
        try {
            java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(800, 50, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = image.createGraphics();
            g.setFont(new java.awt.Font(java.awt.Font.DIALOG, java.awt.Font.PLAIN, 12));
            // the Plugins dialog prefixes the description like this
            org.openide.awt.HtmlRenderer.renderHTML("<html>Description : " + description, g, 0, 20, 800, 50,
                    g.getFont(), java.awt.Color.BLACK, org.openide.awt.HtmlRenderer.STYLE_TRUNCATE, true);
            g.dispose();
        } finally {
            logger.removeHandler(handler);
        }

        then(warnings).extracting(java.util.logging.LogRecord::getMessage).isEmpty();
    }

    private static Document parsePom() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try (InputStream in = Files.newInputStream(Path.of("pom.xml"))) {
            return factory.newDocumentBuilder().parse(in);
        }
    }
}
