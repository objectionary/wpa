/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.jcabi.log.Logger;
import com.jcabi.xml.XML;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import org.cactoos.collection.CollectionEnvelope;
import org.cactoos.list.ListOf;

/**
 * Defects filtered by the {@code +unlint} metas of their sources.
 *
 * <p>Every defect is dropped when the source where it was found
 * contains a matching {@code +unlint} meta.</p>
 *
 * @since 0.74.0
 */
final class Unlinted extends CollectionEnvelope<Defect> {

    /**
     * Ctor.
     *
     * @param origin Origin defects
     * @param pkg The XMIR sources, keyed by program name
     */
    Unlinted(final Iterable<Defect> origin, final Map<String, XML> pkg) {
        super(new ListOf<>(Unlinted.filter(origin, pkg)));
    }

    private static Collection<Defect> filter(
        final Iterable<Defect> origin, final Map<String, XML> pkg
    ) {
        final Collection<Defect> defects = new ArrayList<>(0);
        for (final Defect defect : origin) {
            final XML xmir = pkg.get(defect.object());
            if (xmir == null) {
                throw new IllegalArgumentException(
                    Logger.format(
                        "The \"%s\" defect was found in \"%s\", but this source is not in scope (%[list]s), how come?",
                        defect.rule(), defect.object(), pkg.keySet()
                    )
                );
            }
            defects.addAll(new LtUnlint(defect).defects(xmir));
        }
        return defects;
    }
}
