/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.jcabi.xml.XML;
import java.io.IOException;
import java.util.Map;
import org.cactoos.list.ListOf;
import org.cactoos.map.MapEntry;
import org.cactoos.map.MapOf;
import org.eolang.parser.EoSyntax;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link Unlinted}.
 *
 * @since 0.74.0
 */
final class UnlintedTest {

    @Test
    void throwsWhenDefectIsOutsideOfTheScope() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new Unlinted(
                new ListOf<>(
                    new Defect.Default(
                        "some",
                        Severity.ERROR,
                        "stdin",
                        42,
                        "Foo lint fails!"
                    )
                ),
                new MapOf<>(
                    "x",
                    new EoSyntax(
                        "[] > x"
                    ).parsed()
                )
            ),
            "Exception should be thrown, but it was not"
        );
    }

    @Test
    void throwsCorrectMessageWhenDefectIsOutsideOfTheScope() {
        MatcherAssert.assertThat(
            "Thrown exception message should contain expected text",
            Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> new Unlinted(
                    new ListOf<>(
                        new Defect.Default(
                            "some",
                            Severity.ERROR,
                            "stdin",
                            42,
                            "Foo lint fails!"
                        )
                    ),
                    new MapOf<>(
                        "x",
                        new EoSyntax(
                            "[] > x"
                        ).parsed()
                    )
                ),
                "Exception should be thrown, but it was not"
            ).getMessage(),
            Matchers.containsString(
                "defect was found in \"stdin\", but this source is not in scope"
            )
        );
    }

    @Test
    void returnsDefectsWithoutUnlints() throws IOException {
        final Map<String, XML> pkg = new MapOf<String, XML>(
            new MapEntry<>("foo", new EoSyntax("[] > foo").parsed()),
            new MapEntry<>("bar", new EoSyntax("[] > foo").parsed())
        );
        MatcherAssert.assertThat(
            "Returned defect does not match with expected",
            new Unlinted(new LtObjectIsNotUnique().defects(pkg), pkg),
            Matchers.allOf(
                Matchers.hasSize(2),
                Matchers.hasToString(
                    Matchers.containsString(
                        "[foo object-is-not-unique ERROR]"
                    )
                )
            )
        );
    }

    @Test
    void dropsDefectSuppressedByUnlintMeta() throws IOException {
        final Map<String, XML> pkg = new MapOf<String, XML>(
            new MapEntry<>(
                "foo",
                new EoSyntax(
                    String.join(
                        System.lineSeparator(),
                        "# Foo.",
                        "",
                        "+alias Q.missing",
                        "+unlint incorrect-alias",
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
                        "",
                        "[] > bar"
                    )
                ).parsed()
            )
        );
        MatcherAssert.assertThat(
            "Defect suppressed by +unlint meta should be dropped",
            new Unlinted(new LtIncorrectAlias().defects(pkg), pkg),
            Matchers.allOf(
                Matchers.hasSize(1),
                Matchers.hasToString(
                    Matchers.containsString(
                        "[bar incorrect-alias CRITICAL]"
                    )
                )
            )
        );
    }
}
