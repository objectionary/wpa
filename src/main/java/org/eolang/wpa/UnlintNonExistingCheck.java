/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import com.github.lombrozo.xnav.Xnav;
import com.jcabi.xml.XML;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Check for `+unlint` metas suppressing non-existing defects in WPA scope.
 *
 * <p>This is a second-order check: unlike peer {@link Lint lints}, it doesn't
 * search for defects itself. It validates every {@code +unlint} annotation
 * that addresses a WPA rule against the defects already found by the lints,
 * and reports those annotations that suppress nothing. This makes the rule
 * non-negotiable: the check can't be disabled with {@code +unlint}.</p>
 *
 * @since 0.74.0
 */
final class UnlintNonExistingCheck implements Check {

    /**
     * Full canonical WPA scope, used to determine which rule names
     * this check manages. Lints disabled via {@code without()} are
     * still WPA-scoped, so their {@code +unlint} annotations are still checked.
     */
    private static final Set<String> SCOPE = StreamSupport.stream(
        new WpaLints().spliterator(), false
    ).map(Lint::name).collect(Collectors.toSet());

    @Override
    public String name() {
        return "unlint-non-existing-defect";
    }

    @Override
    public Collection<Defect> defects(
        final Map<String, XML> pkg, final Collection<Defect> computed
    ) {
        return this.packageDefects(
            pkg,
            UnlintNonExistingCheck.existing(computed),
            UnlintNonExistingCheck.SCOPE
        );
    }

    private static Map<String, Map<String, List<Integer>>> existing(
        final Collection<Defect> computed
    ) {
        return computed.stream().collect(
            Collectors.groupingBy(
                Defect::object,
                Collectors.groupingBy(
                    Defect::rule,
                    Collectors.mapping(Defect::line, Collectors.toList())
                )
            )
        );
    }

    private Collection<Defect> packageDefects(
        final Map<String, XML> pkg, final Map<String, Map<String, List<Integer>>> existing,
        final Set<String> scope
    ) {
        return pkg.values().stream().flatMap(
            xmir -> this.sourceDefects(
                xmir,
                existing.getOrDefault(new ProgramName(xmir).get(), Map.of()),
                scope
            ).stream()
        ).collect(Collectors.toList());
    }

    private Collection<Defect> sourceDefects(
        final XML xmir, final Map<String, List<Integer>> existing,
        final Set<String> scope
    ) {
        return new Xnav(xmir.inner()).path("/object/metas/meta[head='unlint']/tail")
            .map(xnav -> xnav.text().get())
            .distinct()
            .filter(unlint -> scope.contains(unlint.split(":", -1)[0]))
            .filter(new DefectMissing(existing)::apply).flatMap(
                unlint -> new Xnav(xmir.inner()).path(
                    String.format(
                        "object/metas/meta[head='unlint' and tail='%s']/@line", unlint
                    )
                ).map(
                    xnav -> new Defect.Default(
                        this.name(),
                        Severity.WARNING,
                        new ProgramName(xmir).get(),
                        Integer.parseInt(xnav.text().get()),
                        String.format(
                            "Unlinting rule '%s' doesn't make sense, since there are no defects with it",
                            unlint
                        )
                    )
                )
            ).collect(Collectors.toList());
    }
}
