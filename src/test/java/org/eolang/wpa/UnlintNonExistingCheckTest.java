/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.jcabi.xml.XML;
import com.jcabi.xml.XMLDocument;
import java.io.IOException;
import java.util.Map;
import org.cactoos.list.ListOf;
import org.cactoos.map.MapEntry;
import org.cactoos.map.MapOf;
import org.eolang.parser.EoSyntax;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link UnlintNonExistingCheck}.
 *
 * @since 0.74.0
 */
final class UnlintNonExistingCheckTest {

    @Test
    void allowsUnlintingExistingWpaDefects() throws IOException {
        final Map<String, XML> pkg = new MapOf<String, XML>(
            new MapEntry<>(
                "foo",
                UnlintNonExistingCheckTest.source(
                    "# Foo.",
                    "",
                    "+unlint object-is-not-unique",
                    "",
                    "[] > foo"
                )
            ),
            new MapEntry<>(
                "bar",
                UnlintNonExistingCheckTest.source(
                    "# Bar.",
                    "",
                    "+unlint object-is-not-unique",
                    "",
                    "[] > foo"
                )
            )
        );
        MatcherAssert.assertThat(
            "Check should not complain, since program has WPA defects",
            new UnlintNonExistingCheck().defects(
                pkg,
                new LtObjectIsNotUnique().defects(pkg)
            ),
            Matchers.emptyIterable()
        );
    }

    @Test
    void catchesUnlintOfNonExistingWpaDefects() throws IOException {
        MatcherAssert.assertThat(
            "Defects are not empty, but they should be, since +unlint unlints non-existing defect",
            new UnlintNonExistingCheck().defects(
                new MapOf<>(
                    "bar",
                    UnlintNonExistingCheckTest.source(
                        "# Bar",
                        "",
                        "+unlint object-is-not-unique",
                        "",
                        "[] > bar"
                    )
                ),
                new LtObjectIsNotUnique().defects(
                    new MapOf<>(
                        "bar",
                        UnlintNonExistingCheckTest.source(
                            "# Bar",
                            "",
                            "+unlint object-is-not-unique",
                            "",
                            "[] > bar"
                        )
                    )
                )
            ),
            Matchers.hasSize(Matchers.greaterThan(0))
        );
    }

    @Test
    void allowsNoUnlints() {
        MatcherAssert.assertThat(
            "Defects are not empty, but they should",
            new UnlintNonExistingCheck().defects(
                new MapOf<String, XML>(
                    new MapEntry<>(
                        "f",
                        new XMLDocument(
                            String.join(
                                System.lineSeparator(),
                                "<object>",
                                "  <o name='f'/>",
                                "</object>"
                            )
                        )
                    ),
                    new MapEntry<>(
                        "fa",
                        new XMLDocument(
                            String.join(
                                System.lineSeparator(),
                                "<object>",
                                "  <o name='fa'/>",
                                "</object>"
                            )
                        )
                    )
                ),
                new ListOf<>()
            ),
            Matchers.emptyIterable()
        );
    }

    @Test
    void doesNotReportNonWpaUnlintRules() throws IOException {
        MatcherAssert.assertThat(
            "Non-WPA unlint rules should not be flagged as unlint-non-existing-defect",
            new UnlintNonExistingCheck().defects(
                new MapOf<>(
                    "foo",
                    UnlintNonExistingCheckTest.source(
                        "# Foo.",
                        "",
                        "+unlint redundant-object",
                        "",
                        "[] > foo"
                    )
                ),
                new ListOf<>()
            ),
            Matchers.emptyIterable()
        );
    }

    @Test
    void allowsExistingUnlintWithLineNumber() throws IOException {
        MatcherAssert.assertThat(
            "An existing defect should be able to be unlinted with line number",
            new UnlintNonExistingCheck().defects(
                new MapOf<>(
                    "foo",
                    UnlintNonExistingCheckTest.source(
                        "# Foo.",
                        "",
                        "+unlint incorrect-alias:7",
                        "",
                        "[] > foo"
                    )
                ),
                new ListOf<>(UnlintNonExistingCheckTest.defect("foo", 7))
            ),
            Matchers.emptyIterable()
        );
    }

    @Test
    void catchesNonExistingUnlintWithLineNumber() throws IOException {
        MatcherAssert.assertThat(
            "Non existing defect with line number should be reported",
            new UnlintNonExistingCheck().defects(
                new MapOf<>(
                    "foo",
                    UnlintNonExistingCheckTest.source(
                        "# Foo.",
                        "",
                        "+unlint incorrect-alias:26",
                        "",
                        "[] > foo"
                    )
                ),
                new ListOf<>(UnlintNonExistingCheckTest.defect("foo", 42))
            ),
            Matchers.hasSize(Matchers.greaterThan(0))
        );
    }

    @Test
    void allowsUnlintForDefectsInTheLineRange() throws IOException {
        MatcherAssert.assertThat(
            "Defects are not empty, but they should",
            new UnlintNonExistingCheck().defects(
                new MapOf<>(
                    "foo",
                    UnlintNonExistingCheckTest.source(
                        "# Foo.",
                        "",
                        "+unlint incorrect-alias:6-8",
                        "",
                        "[] > foo"
                    )
                ),
                new ListOf<>(
                    UnlintNonExistingCheckTest.defect("foo", 6),
                    UnlintNonExistingCheckTest.defect("foo", 7),
                    UnlintNonExistingCheckTest.defect("foo", 8)
                )
            ),
            Matchers.emptyIterable()
        );
    }

    @Test
    void catchesUnlintWithOutOfRangeLines() throws IOException {
        MatcherAssert.assertThat(
            "Defects are empty, but they should not",
            new UnlintNonExistingCheck().defects(
                new MapOf<>(
                    "foo",
                    UnlintNonExistingCheckTest.source(
                        "# Foo.",
                        "",
                        "+unlint incorrect-alias:13-45",
                        "",
                        "[] > foo"
                    )
                ),
                new ListOf<>(
                    UnlintNonExistingCheckTest.defect("foo", 3),
                    UnlintNonExistingCheckTest.defect("foo", 4)
                )
            ),
            Matchers.iterableWithSize(1)
        );
    }

    @Test
    void catchesUnlintWithSomeLineOutOfRange() throws IOException {
        MatcherAssert.assertThat(
            "Defects are empty, but they should not",
            new UnlintNonExistingCheck().defects(
                new MapOf<>(
                    "foo",
                    UnlintNonExistingCheckTest.source(
                        "# Foo.",
                        "",
                        "+unlint incorrect-alias:2-6",
                        "",
                        "[] > foo"
                    )
                ),
                new ListOf<>(
                    UnlintNonExistingCheckTest.defect("foo", 7),
                    UnlintNonExistingCheckTest.defect("foo", 8),
                    UnlintNonExistingCheckTest.defect("foo", 9)
                )
            ),
            Matchers.iterableWithSize(1)
        );
    }

    @Test
    void allowsValidUnlintRangeWithSameRuleDefectInAnotherSource() throws IOException {
        MatcherAssert.assertThat(
            "It must have no defects",
            new UnlintNonExistingCheck().defects(
                new MapOf<String, XML>(
                    new MapEntry<>(
                        "foo",
                        UnlintNonExistingCheckTest.source(
                            "# Foo.",
                            "",
                            "+unlint incorrect-alias:4-4",
                            "+alias Q.missing",
                            "",
                            "[] > foo"
                        )
                    ),
                    new MapEntry<>(
                        "bar",
                        UnlintNonExistingCheckTest.source(
                            "# Bar.",
                            "",
                            "+alias Q.missing",
                            "[] > bar"
                        )
                    )
                ),
                new ListOf<>(
                    UnlintNonExistingCheckTest.defect("foo", 4),
                    UnlintNonExistingCheckTest.defect("bar", 3)
                )
            ),
            Matchers.emptyIterable()
        );
    }

    private static XML source(final String... lines) throws IOException {
        return new EoSyntax(
            String.join(System.lineSeparator(), lines)
        ).parsed();
    }

    private static Defect defect(final String object, final int line) {
        return new Defect.Default(
            "incorrect-alias",
            Severity.WARNING,
            object,
            line,
            "The alias is not correct"
        );
    }
}
