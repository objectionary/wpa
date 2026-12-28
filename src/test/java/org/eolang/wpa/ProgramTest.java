/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.jcabi.xml.XML;
import com.yegor256.Mktmp;
import com.yegor256.MktmpResolver;
import com.yegor256.Together;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import matchers.DefectMatcher;
import org.cactoos.list.ListOf;
import org.cactoos.map.MapEntry;
import org.cactoos.map.MapOf;
import org.cactoos.set.SetOf;
import org.eolang.parser.EoSyntax;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Test for {@link Program}.
 *
 * @since 0.1.0
 */
@ExtendWith(MktmpResolver.class)
final class ProgramTest {

    @ParameterizedTest
    @ValueSource(strings = {"README.md", "ignored.xml", "sample.xmir.bak"})
    void ignoresUnrelatedFiles(final String name, @Mktmp final Path dir) throws IOException {
        Files.writeString(dir.resolve(name), "This is not XML", StandardCharsets.UTF_8);
        MatcherAssert.assertThat(
            "The XMIR source was not analyzed alongside the unrelated file",
            new Program(
                this.withSource(
                    dir,
                    "nested/first.xmir",
                    String.join(
                        System.lineSeparator(),
                        "# First.",
                        "",
                        "+package nested",
                        "+alias missing.object",
                        "",
                        "[] > first"
                    )
                )
            ).defects(),
            Matchers.hasItem(
                Matchers.hasToString(Matchers.containsString("incorrect-alias/W CRITICAL"))
            )
        );
    }

    @Test
    void keepsSourcesAfterCallerClearsMap() throws IOException {
        final Map<String, XML> sources = new LinkedHashMap<>();
        sources.put(
            "original",
            new EoSyntax(
                String.join(
                    System.lineSeparator(),
                    "# Original.",
                    "",
                    "+alias missing.object",
                    "",
                    "[] > original"
                )
            ).parsed()
        );
        final Program program = new Program(sources);
        sources.clear();
        MatcherAssert.assertThat(
            "The program lost its original source after the caller cleared the map",
            program.defects(),
            Matchers.hasItem(
                Matchers.hasToString(Matchers.containsString("incorrect-alias/W CRITICAL"))
            )
        );
    }

    @Test
    void checksSimple(@Mktmp final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "the defect is found",
            new Program(
                this.withSource(
                    dir,
                    "a/b/c/first.xmir",
                    String.join(
                        System.lineSeparator(),
                        "# First.",
                        "",
                        "+package a.b.c",
                        "+alias ttt.x obj",
                        "",
                        "[] > first"
                    )
                )
            ).defects(),
            Matchers.allOf(
                Matchers.<Defect>iterableWithSize(Matchers.greaterThan(0)),
                Matchers.<Defect>everyItem(new DefectMatcher())
            )
        );
    }

    @Test
    void skipsAllWarnings(@Mktmp final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "the defect is found",
            new Program(
                this.withSource(
                    dir,
                    "foo.xmir",
                    String.join(
                        System.lineSeparator(),
                        "# Test.",
                        "",
                        "+alias a.b.nowhere",
                        "+unlint incorrect-alias",
                        "",
                        "[] > foo"
                    )
                )
            ).defects(),
            Matchers.emptyIterable()
        );
    }

    @Tag("deep")
    @RepeatedTest(5)
    void checksInParallel(@Mktmp final Path dir) throws IOException {
        this.withSource(
            dir,
            "foo.xmir",
            String.join(
                System.lineSeparator(),
                "# first.",
                "# second.",
                "",
                "[] > foo"
            )
        );
        MatcherAssert.assertThat(
            "",
            new SetOf<>(
                new Together<>(
                    thread -> new Program(dir).defects().size()
                )
            ).size(),
            Matchers.equalTo(1)
        );
    }

    @Test
    void doesNotThrowIoException() {
        Assertions.assertDoesNotThrow(
            () -> new Program(new ListOf<>()).defects(),
            "Exception was thrown, but it should not be"
        );
    }

    @Test
    void createsProgramWithoutOneLint(@Mktmp final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "Defects for disabled lint are not empty, but should be",
            new Program(
                this.withSource(
                    dir,
                    "bar.xmir",
                    String.join(
                        System.lineSeparator(),
                        "# first.",
                        "# second.",
                        "",
                        "+alias x.y.ta",
                        "",
                        "[] > bar"
                    )
                )
            ).without("incorrect-alias").defects().stream()
                .filter(defect -> "incorrect-alias".equals(defect.rule()))
                .collect(Collectors.toList()),
            Matchers.emptyIterable()
        );
    }

    @Test
    void createsProgramWithoutMultipleLints(@Mktmp final Path dir) throws IOException {
        MatcherAssert.assertThat(
            "Defects for disabled lint are not empty, but should be",
            new Program(
                this.withSource(
                    dir,
                    "bar.xmir",
                    String.join(
                        System.lineSeparator(),
                        "# first.",
                        "# second.",
                        "",
                        "+alias aaa.t",
                        "",
                        "[] > bar"
                    )
                ),
                this.withSource(
                    dir,
                    "foo-test.xmir",
                    String.join(
                        System.lineSeparator(),
                        "# Foo.",
                        "",
                        "[] > foo",
                        "  x 2 52 > o",
                        "  x 1 > i"
                    )
                )
            ).without("incorrect-alias", "object-is-not-unique").defects(),
            Matchers.emptyIterable()
        );
    }

    @ParameterizedTest
    @ValueSource(
        strings = {"object-is-not-unique", "object-is-not-unique:1"}
    )
    void catchesBrokenUnlintAfterLintWasRemoved(final String lid) throws IOException {
        MatcherAssert.assertThat(
            "Found defect does not match with expected",
            new Program(
                new MapOf<>(
                    "f",
                    new EoSyntax(
                        String.join(
                            System.lineSeparator(),
                            String.format("+unlint %s", lid),
                            "",
                            "# F.",
                            "[] > f"
                        )
                    ).parsed()
                )
            ).without("object-is-not-unique").defects(),
            Matchers.allOf(
                Matchers.iterableWithSize(1),
                Matchers.hasItem(
                    Matchers.hasToString(
                        Matchers.allOf(
                            Matchers.containsString("unlint-non-existing-defect"),
                            Matchers.containsString(
                                String.format("Unlinting rule '%s' doesn't make sense,", lid)
                            ),
                            Matchers.containsString("since there are no defects with it")
                        )
                    )
                )
            )
        );
    }

    @Test
    void doesNotAllowUnlintingTheNonExistingDefectCheckItself() throws IOException {
        MatcherAssert.assertThat(
            "The +unlint meta of the check itself must not suppress its defects",
            new Program(
                new MapOf<>(
                    "f",
                    new EoSyntax(
                        String.join(
                            System.lineSeparator(),
                            "# F.",
                            "",
                            "+unlint unlint-non-existing-defect",
                            "+unlint object-is-not-unique",
                            "",
                            "[] > f"
                        )
                    ).parsed()
                )
            ).defects().stream()
                .filter(defect -> defect.rule().startsWith("unlint-non-existing-defect"))
                .collect(Collectors.toList()),
            Matchers.iterableWithSize(1)
        );
    }

    @Test
    void doesNotRunUnlintNonExistingDefectWhenExcluded() throws IOException {
        MatcherAssert.assertThat(
            "unlint-non-existing-defect should produce no defects when excluded via without()",
            new Program(
                new MapOf<>(
                    "f",
                    new EoSyntax(
                        String.join(
                            System.lineSeparator(),
                            "# F.",
                            "",
                            "+unlint object-is-not-unique",
                            "",
                            "[] > f"
                        )
                    ).parsed()
                )
            ).without("unlint-non-existing-defect").defects().stream()
                .filter(defect -> defect.rule().startsWith("unlint-non-existing-defect"))
                .collect(Collectors.toList()),
            Matchers.emptyIterable()
        );
    }

    @Test
    void outputsInformationAboutWpaScope() throws IOException {
        MatcherAssert.assertThat(
            "Found defects don't contain information about WPA scope, but they should",
            new Program(
                new MapOf<>(
                    "foo",
                    new EoSyntax(
                        String.join(
                            System.lineSeparator(),
                            "+alias ttt.x",
                            System.lineSeparator(),
                            "# Foo",
                            "",
                            "[] > foo"
                        )
                    ).parsed()
                )
            ).defects(),
            Matchers.hasItem(
                Matchers.hasToString(
                    Matchers.containsString("incorrect-alias/W CRITICAL")
                )
            )
        );
    }

    @Test
    void suppressesOnlyOwningSourcesDefectWithValidUnlintRange() throws IOException {
        MatcherAssert.assertThat(
            "Defects don't match with expected",
            new Program(
                new MapOf<String, XML>(
                    new MapEntry<>(
                        "foo",
                        new EoSyntax(
                            String.join(
                                System.lineSeparator(),
                                "# Foo.",
                                "",
                                "+unlint incorrect-alias:4-4",
                                "+alias Q.missing",
                                "",
                                "[] > foo"
                            )
                        ).parsed()
                    ),
                    new MapEntry<>(
                        "bar",
                        new EoSyntax(
                            String.join(
                                System.lineSeparator(),
                                "# Bar.",
                                "",
                                "+alias Q.missing",
                                "[] > bar"
                            )
                        ).parsed()
                    )
                )
            ).defects(),
            Matchers.allOf(
                Matchers.iterableWithSize(1),
                Matchers.hasToString(Matchers.containsString("[bar incorrect-alias/W CRITICAL]:3"))
            )
        );
    }

    private Path withSource(final Path dir, final String name,
        final String text) throws IOException {
        final Path path = dir.resolve(name);
        path.toFile().getParentFile().mkdirs();
        Files.write(
            path,
            new EoSyntax(
                text
            ).parsed().toString().getBytes(StandardCharsets.UTF_8)
        );
        return dir;
    }
}
