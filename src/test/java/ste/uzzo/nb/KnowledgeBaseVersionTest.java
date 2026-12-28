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

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

import static org.assertj.core.api.BDDAssertions.then;

class KnowledgeBaseVersionTest {

    private FileObject uzz;

    @BeforeEach
    void setUp() throws IOException {
        uzz = FileUtil.createMemoryFileSystem().getRoot().createFolder("uzz");
    }

    @Test
    void parses_the_version_line() {
        then(KnowledgeBaseVersion.parse("# Title\n\n**Version**: 0.0.3\n\nText.")).isEqualTo("0.0.3");
        then(KnowledgeBaseVersion.parse("**Version**:   1.12.0  \n")).isEqualTo("1.12.0");
    }

    @Test
    void text_without_a_version_line_has_no_version() {
        then(KnowledgeBaseVersion.parse("# Uzzo Knowledge Base Version\n\nnothing here")).isNull();
        then(KnowledgeBaseVersion.parse("")).isNull();
    }

    @Test
    void reads_the_version_of_a_knowledge_base() throws IOException {
        write("**Version**: 0.0.2\n");

        then(KnowledgeBaseVersion.of(uzz)).isEqualTo("0.0.2");
    }

    @Test
    void missing_version_file_has_no_version() {
        then(KnowledgeBaseVersion.of(uzz)).isNull();
    }

    @Test
    void reflects_changes_to_the_version_file() throws IOException {
        write("**Version**: 0.0.2\n");
        then(KnowledgeBaseVersion.of(uzz)).isEqualTo("0.0.2");

        write("**Version**: 0.0.3\n");
        then(KnowledgeBaseVersion.of(uzz)).isEqualTo("0.0.3");
    }

    @Test
    void compares_versions_numerically() {
        then(KnowledgeBaseVersion.compare("0.0.2", "0.0.3")).isNegative();
        then(KnowledgeBaseVersion.compare("0.0.3", "0.0.3")).isZero();
        then(KnowledgeBaseVersion.compare("0.0.4", "0.0.3")).isPositive();
        then(KnowledgeBaseVersion.compare("0.0.10", "0.0.9")).isPositive();
        then(KnowledgeBaseVersion.compare("0.1", "0.0.9")).isPositive();
        then(KnowledgeBaseVersion.compare("1.0", "1.0.0")).isZero();
    }

    @Test
    void no_version_is_older_than_any_version() {
        then(KnowledgeBaseVersion.compare(null, "0.0.1")).isNegative();
        then(KnowledgeBaseVersion.compare("0.0.1", null)).isPositive();
        then(KnowledgeBaseVersion.compare(null, null)).isZero();
    }

    @Test
    void reads_the_bundled_version() throws IOException {
        KnowledgeBaseContent content = new KnowledgeBaseInitializerTest.StubContent(
                java.util.Map.of("version.md", "**Version**: 0.0.3\n"));

        then(KnowledgeBaseVersion.of(content)).isEqualTo("0.0.3");
        then(KnowledgeBaseVersion.of(new KnowledgeBaseInitializerTest.StubContent(java.util.Map.of()))).isNull();
    }

    @Test
    void the_module_bundles_version_0_0_3() {
        then(KnowledgeBaseVersion.of(ClasspathKnowledgeBaseContent.of(getClass().getClassLoader()))).isEqualTo("0.0.3");
    }

    private void write(String text) throws IOException {
        FileObject file = uzz.getFileObject("version.md");
        if (file == null) {
            file = uzz.createData("version.md");
        }
        try (OutputStream out = file.getOutputStream()) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }
}
