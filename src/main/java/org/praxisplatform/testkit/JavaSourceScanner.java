package org.praxisplatform.testkit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Shared source-file scanning utilities used by {@code praxis-host-testkit} gates.
 */
public final class JavaSourceScanner {

    private JavaSourceScanner() {
    }

    /** Lists all {@code .java} files under {@code root} in deterministic sorted order. */
    public static List<Path> listJavaFiles(Path root) {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(path -> Files.isRegularFile(path) && path.toString().endsWith(".java"))
                    .sorted()
                    .toList();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to walk Java source root: " + root, ex);
        }
    }

    /** Reads a UTF-8 file safely. */
    public static String readUtf8(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read source file: " + file, ex);
        }
    }

    /**
     * Strips Java line ({@code //}) and block ({@code /* ... *\/}) comments while preserving
     * string/char literals and newline positions so reported line numbers remain accurate.
     */
    public static String stripComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int len = source.length();
        boolean inLineComment = false;
        boolean inBlockComment = false;
        boolean inString = false;
        boolean inTextBlock = false;
        boolean inChar = false;
        boolean escaped = false;

        for (int i = 0; i < len; i++) {
            char c = source.charAt(i);
            char next = i + 1 < len ? source.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                    out.append('\n');
                } else {
                    out.append(' ');
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    out.append("  ");
                    i++;
                } else if (c == '\n') {
                    out.append('\n');
                } else {
                    out.append(' ');
                }
                continue;
            }
            if (inTextBlock) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"' && next == '"' && i + 2 < len && source.charAt(i + 2) == '"') {
                    out.append("\"\"");
                    i += 2;
                    inTextBlock = false;
                }
                continue;
            }
            if (inString) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (inChar) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '\'') {
                    inChar = false;
                }
                continue;
            }
            if (c == '/' && next == '/') {
                inLineComment = true;
                out.append("  ");
                i++;
                continue;
            }
            if (c == '/' && next == '*') {
                inBlockComment = true;
                out.append("  ");
                i++;
                continue;
            }
            if (c == '"' && next == '"' && i + 2 < len && source.charAt(i + 2) == '"') {
                inTextBlock = true;
                out.append("\"\"\"");
                i += 2;
                continue;
            }
            if (c == '"') {
                inString = true;
                out.append(c);
                continue;
            }
            if (c == '\'') {
                inChar = true;
                out.append(c);
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    /**
     * Strips Java comments ({@code //}, {@code /* ... *\/}), char literals, string literals, and
     * text blocks ({@code """..."""}) while preserving exact length and newline positions so
     * line numbers and offsets align with {@link #stripComments(String)}.
     */
    public static String stripCommentsAndStringLiterals(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int len = source.length();
        boolean inLineComment = false;
        boolean inBlockComment = false;
        boolean inString = false;
        boolean inTextBlock = false;
        boolean inChar = false;
        boolean escaped = false;

        for (int i = 0; i < len; i++) {
            char c = source.charAt(i);
            char next = i + 1 < len ? source.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                    out.append('\n');
                } else {
                    out.append(' ');
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    out.append("  ");
                    i++;
                } else if (c == '\n') {
                    out.append('\n');
                } else {
                    out.append(' ');
                }
                continue;
            }
            if (inTextBlock) {
                if (escaped) {
                    out.append(c == '\n' ? '\n' : ' ');
                    escaped = false;
                } else if (c == '\\') {
                    out.append(' ');
                    escaped = true;
                } else if (c == '"' && next == '"' && i + 2 < len && source.charAt(i + 2) == '"') {
                    out.append("   ");
                    i += 2;
                    inTextBlock = false;
                } else {
                    out.append(c == '\n' ? '\n' : ' ');
                }
                continue;
            }
            if (inString) {
                if (escaped) {
                    out.append(c == '\n' ? '\n' : ' ');
                    escaped = false;
                } else if (c == '\\') {
                    out.append(' ');
                    escaped = true;
                } else if (c == '"') {
                    out.append(' ');
                    inString = false;
                } else {
                    out.append(c == '\n' ? '\n' : ' ');
                }
                continue;
            }
            if (inChar) {
                if (escaped) {
                    out.append(c == '\n' ? '\n' : ' ');
                    escaped = false;
                } else if (c == '\\') {
                    out.append(' ');
                    escaped = true;
                } else if (c == '\'') {
                    out.append(' ');
                    inChar = false;
                } else {
                    out.append(c == '\n' ? '\n' : ' ');
                }
                continue;
            }
            if (c == '/' && next == '/') {
                inLineComment = true;
                out.append("  ");
                i++;
                continue;
            }
            if (c == '/' && next == '*') {
                inBlockComment = true;
                out.append("  ");
                i++;
                continue;
            }
            if (c == '"' && next == '"' && i + 2 < len && source.charAt(i + 2) == '"') {
                inTextBlock = true;
                out.append("   ");
                i += 2;
                continue;
            }
            if (c == '"') {
                inString = true;
                out.append(' ');
                continue;
            }
            if (c == '\'') {
                inChar = true;
                out.append(' ');
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    /** Computes the 1-based line number of {@code offset} inside {@code text}. */
    public static int lineNumberAt(String text, int offset) {
        int line = 1;
        int limit = Math.min(Math.max(0, offset), text.length());
        for (int i = 0; i < limit; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** Resolves a package name directory beneath a Java source root. */
    public static Path packageDirectory(Path sourceRoot, String basePackage) {
        if (basePackage == null || basePackage.isBlank()) {
            return sourceRoot;
        }
        return sourceRoot.resolve(basePackage.replace('.', '/'));
    }
}
