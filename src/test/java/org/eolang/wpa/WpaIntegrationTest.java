/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.yegor256.Mktmp;
import com.yegor256.MktmpResolver;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import matchers.DefectMatcher;
import org.eolang.parser.EoSyntax;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Integration tests for {@link Program} with realistic multi-package directory structures.
 *
 * @since 0.1.0
 */
@ExtendWith(MktmpResolver.class)
@SuppressWarnings("JTCOP.RuleEveryTestHasProductionClass")
final class WpaIntegrationTest {

    /**
     * Load the parser and the lints once, before the tests, so that
     * the first test doesn't spend its timeout on this.
     */
    @BeforeAll
    static void warmUp() throws IOException {
        new Program(
            Collections.singletonMap(
                "warm",
                new EoSyntax(
                    String.join(System.lineSeparator(), "# Warm.", "", "[] > warm")
                ).parsed()
            )
        ).defects();
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void analyzesMultipleFoldersAndFiles(@Mktmp final Path tmp) throws IOException {
        final Path iod = tmp.resolve("io");
        final Path txt = tmp.resolve("txt");
        final Path math = tmp.resolve("math");
        this.file(iod, "input.xmir", "# Input.", "", "[size] > input");
        this.file(iod, "output.xmir", "# Output.", "", "[data] > output");
        this.file(iod, "reader.xmir", "# Reader.", "", "[source] > reader");
        this.file(txt, "text.xmir", "# Text.", "", "[raw] > text");
        this.file(txt, "lines.xmir", "# Lines.", "", "[content] > lines");
        this.file(txt, "chars.xmir", "# Chars.", "", "[str] > chars");
        this.file(math, "num.xmir", "# Num.", "", "[value] > num");
        this.file(math, "add.xmir", "# Add.", "", "[left right] > add");
        this.file(math, "max.xmir", "# Max.", "", "[first second] > max");
        MatcherAssert.assertThat(
            "WPA analysis over multiple folders must produce valid defects only",
            new Program(iod, txt, math).defects(),
            Matchers.everyItem(new DefectMatcher())
        );
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void acceptsPartialApplicationAcrossFolders(@Mktmp final Path tmp) throws IOException {
        final Path lib = tmp.resolve("lib");
        final Path app = tmp.resolve("app");
        this.file(
            lib, "util.xmir",
            "# Util.", "", "[] > util", "  helper 1 2 > result"
        );
        this.file(
            lib, "core.xmir",
            "# Core.", "", "[] > core", "  helper 1 2 3 > result"
        );
        this.file(
            app, "main.xmir",
            "# Main.", "", "[] > main", "  helper 42 > x"
        );
        MatcherAssert.assertThat(
            "Partial application across folders must not be reported",
            new Program(lib, app).defects(),
            Matchers.emptyIterable()
        );
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void findsNoInconsistencyInConsistentPackage(@Mktmp final Path tmp) throws IOException {
        final Path pkg = tmp.resolve("consistent");
        this.file(pkg, "foo.xmir", "# Foo.", "", "[a] > foo");
        this.file(pkg, "bar.xmir", "# Bar.", "", "[] > bar", "  foo 1 > x");
        this.file(pkg, "baz.xmir", "# Baz.", "", "[] > baz", "  foo 2 > y");
        MatcherAssert.assertThat(
            "Consistent package must produce no defects with fast lints",
            new Program(pkg).defects(),
            Matchers.emptyIterable()
        );
    }

    private void file(
        final Path dir, final String name, final String... lines
    ) throws IOException {
        final Path path = dir.resolve(name);
        path.toFile().getParentFile().mkdirs();
        Files.write(
            path,
            new EoSyntax(
                String.join(System.lineSeparator(), lines)
            ).parsed().toString().getBytes(StandardCharsets.UTF_8)
        );
    }
}
