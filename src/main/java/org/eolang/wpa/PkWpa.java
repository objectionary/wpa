/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import java.util.Collection;
import java.util.Iterator;
import org.cactoos.iterable.Shuffled;
import org.cactoos.list.ListOf;

/**
 * A collection of lints for Whole Program Analysis (WPA),
 * provided by the {@link Program} class.
 *
 * <p>This class is thread-safe.</p>
 *
 * @since 0.1.0
 */
final class PkWpa implements Iterable<Lint> {

    /**
     * WPA lints.
     */
    private static final Iterable<Lint> WPA = new WpaLints();

    /**
     * Lints.
     */
    private final Iterable<Lint> lints;

    /**
     * Excluded lint names.
     */
    private final Collection<String> excluded;

    /**
     * Default ctor.
     */
    PkWpa() {
        this(PkWpa.WPA, new ListOf<>());
    }

    /**
     * Ctor.
     *
     * @param lints Lints
     * @param exld Excluded lint names
     */
    PkWpa(final Iterable<Lint> lints, final Collection<String> exld) {
        this.lints = lints;
        this.excluded = exld;
    }

    @Override
    public Iterator<Lint> iterator() {
        return new Shuffled<>(
            new WithoutLints(
                this.lints,
                this.excluded
            )
        ).iterator();
    }
}
