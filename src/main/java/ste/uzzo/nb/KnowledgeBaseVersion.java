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
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.openide.filesystems.FileObject;

/**
 * Version of a Uzzo knowledge base, as recorded in its root-level
 * {@code version.md} by the {@code uzzo-workflow-kb} distribution.
 */
final class KnowledgeBaseVersion {

    static final String FILE_NAME = "version.md";

    private static final Pattern VERSION = Pattern.compile("(?m)^\\*\\*Version\\*\\*:\\s*(\\S+)\\s*$");

    private KnowledgeBaseVersion() {
    }

    /** Returns the version in the given {@code version.md} text, or {@code null} if there is none. */
    static String parse(String text) {
        Matcher matcher = VERSION.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    /** Returns the version of the bundled content, or {@code null} if it ships no {@code version.md}. */
    static String of(KnowledgeBaseContent content) {
        try {
            return parse(new String(content.read(FILE_NAME), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Compares two versions numerically, component by component ({@code 0.0.10}
     * is newer than {@code 0.0.9}; missing components count as 0). A
     * {@code null} version is older than any other.
     */
    static int compare(String a, String b) {
        if (a == null || b == null) {
            return a == null ? (b == null ? 0 : -1) : 1;
        }
        String[] left = a.split("\\.");
        String[] right = b.split("\\.");
        for (int i = 0; i < Math.max(left.length, right.length); i++) {
            int diff = Long.compare(number(left, i), number(right, i));
            if (diff != 0) {
                return diff;
            }
        }
        return 0;
    }

    /** Leading digits of the i-th component, 0 when missing or not numeric. */
    private static long number(String[] parts, int i) {
        if (i >= parts.length) {
            return 0;
        }
        Matcher digits = Pattern.compile("^\\d+").matcher(parts[i]);
        return digits.find() ? Long.parseLong(digits.group()) : 0;
    }

    /**
     * Returns the version of the knowledge base rooted at {@code uzzDir}, or
     * {@code null} when {@code version.md} is missing or unreadable (a very
     * old knowledge base). The file is read on every call so that changes are
     * picked up immediately.
     */
    static String of(FileObject uzzDir) {
        uzzDir.refresh();
        FileObject file = uzzDir.getFileObject(FILE_NAME);
        if (file == null || !file.isData()) {
            return null;
        }
        try {
            return parse(new String(file.asBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }
}
