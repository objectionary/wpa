/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.jcabi.xml.XML;
import java.util.Collection;
import java.util.Map;

/**
 * A second-order check over the defects already found by {@link Lint lints}.
 *
 * <p>Unlike a {@link Lint}, a check doesn't search for defects on its
 * own: it receives the whole program package together with the defects
 * computed by all active lints, and reports additional defects about them.
 * Checks run after all lints are done, and their output is not filtered
 * by {@code +unlint} metas.</p>
 *
 * @since 0.74.0
 */
interface Check {

    /**
     * Name of the check.
     *
     * <p>The name is used by {@link Program#without(String...)} to disable
     * the check.</p>
     *
     * @return Check name
     */
    String name();

    /**
     * Defects found by this check, in addition to the ones computed
     * by the lints.
     *
     * @param pkg The XMIR sources to analyze, keyed by program name
     * @param computed The defects found by all active lints
     * @return Additional defects
     */
    Collection<Defect> defects(Map<String, XML> pkg, Collection<Defect> computed);
}
