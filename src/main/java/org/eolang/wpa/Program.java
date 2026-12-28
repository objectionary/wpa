/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.jcabi.xml.XML;
import com.jcabi.xml.XMLDocument;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.cactoos.iterable.Sticky;
import org.cactoos.list.ListOf;
import org.cactoos.list.Synced;

/**
 * Whole EO program, as collection of XMIR sources to analyze.
 * To get the current version of `wpa`, you should read it from
 * MANIFEST.MF file, packaged with library. You can do it like this:
 * <pre>
 * {@code
 * import com.jcabi.manifests.Manifests;
 *
 * final String version = Manifests.read("Wpa-Version");
 * }
 * </pre>
 *
 * @see <a href="https://news.eolang.org/2022-11-25-xmir-guide.html">XMIR</a>
 * @since 0.1.0
 */
public final class Program {

    /**
     * Collection of WPA lints, preloaded on JVM start.
     */
    private static final Iterable<Lint> WPA = new Synced<>(
        new ListOf<>(
            new Sticky<>(
                new PkWpa()
            )
        )
    );

    /**
     * Collection of WPA checks, post-processing the defects
     * found by the lints.
     */
    private static final Iterable<Check> CHECKS = new ListOf<>(
        new UnlintNonExistingCheck()
    );

    /**
     * Lints to use.
     */
    private final Iterable<Lint> lints;

    /**
     * Names of the checks excluded via {@link #without(String...)}.
     * Lints are filtered from the {@link #lints} iterable already,
     * this collection is only used to skip the checks.
     */
    private final Collection<String> excluded;

    /**
     * The program package of XMIR files.
     */
    private final Map<String, XML> pkg;

    /**
     * Ctor.
     *
     * @param dirs The directory
     * @throws IOException If fails
     */
    public Program(final Path... dirs) throws IOException {
        this(Arrays.asList(dirs));
    }

    /**
     * Ctor.
     *
     * <p>Pay attention, it's important to use {@link Collection} as a type
     * of argument, because {@link Path} implements {@link Iterable}.</p>
     *
     * @param dirs The directory
     * @throws IOException If fails
     */
    public Program(final Collection<Path> dirs) throws IOException {
        this(Program.discover(dirs));
    }

    /**
     * Ctor.
     *
     * @param map The map with them
     */
    public Program(final Map<String, XML> map) {
        this(map, Program.WPA, new ListOf<>());
    }

    /**
     * Ctor.
     *
     * <p>This constructor is for internal use only. It is not supposed
     * to be visible by end-users. Keep it this way!</p>
     *
     * @param map The map with them
     * @param list The lints
     * @param exld Names of the excluded checks
     * @checkstyle ConstructorsCodeFreeCheck (5 lines)
     */
    Program(final Map<String, XML> map, final Iterable<Lint> list, final Collection<String> exld) {
        this.pkg = Collections.unmodifiableMap(new LinkedHashMap<>(map));
        this.lints = list;
        this.excluded = exld;
    }

    /**
     * Program with disabled lints.
     *
     * @param names Lint names
     * @return Program analysis without specifics names
     */
    public Program without(final String... names) {
        return new Program(this.pkg, new WpaWithout(names), new ListOf<>(names));
    }

    /**
     * Find all possible defects in the EO program.
     *
     * <p>First, all lints are run over the whole package. Then the
     * defects they found are filtered by the {@code +unlint} metas,
     * and finally the {@link Check checks} post-process the
     * raw defects found by the lints.</p>
     *
     * @return All defects found
     * @see <a href="https://news.eolang.org/2022-11-25-xmir-guide.html">
     *  XMIR guide</a>
     * @see <a href="https://www.eolang.org/XMIR.html">XMIR specification</a>
     * @see <a href="https://www.eolang.org/XMIR.xsd">XMIR schema</a>
     */
    public Collection<Defect> defects() {
        final Collection<Defect> found = new ArrayList<>(0);
        for (final Lint lint : this.lints) {
            try {
                found.addAll(lint.defects(this.pkg));
            } catch (final IOException exception) {
                throw new IllegalStateException(
                    String.format(
                        "Failed to find defects in '%s' package with '%s' lint",
                        this.pkg,
                        lint
                    ),
                    exception
                );
            }
        }
        final Collection<Defect> defects = new Unlinted(found, this.pkg);
        for (final Check check : Program.CHECKS) {
            if (!this.excluded.contains(check.name())) {
                defects.addAll(check.defects(this.pkg, found));
            }
        }
        return new ScopedDefects(defects, "W");
    }

    private static Map<String, XML> discover(
        final Iterable<Path> dirs
    ) throws IOException {
        final Map<String, XML> map = new HashMap<>(0);
        for (final Path dir : dirs) {
            map.putAll(Program.discover(dir));
        }
        return map;
    }

    private static Map<String, XML> discover(final Path dir)
        throws IOException {
        final Map<String, XML> map = new HashMap<>(0);
        Files.walkFileTree(
            dir,
            new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(
                    final Path file, final BasicFileAttributes attrs
                ) {
                    try {
                        if (file.getFileName().toString().endsWith(".xmir")) {
                            map.put(
                                new XmirKey(file, dir).asString(),
                                new XMLDocument(file)
                            );
                        }
                    } catch (final FileNotFoundException ex) {
                        throw new IllegalArgumentException(ex);
                    }
                    return FileVisitResult.CONTINUE;
                }
            }
        );
        return map;
    }
}
