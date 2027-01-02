/*
 * SPDX-FileCopyrightText: Copyright (c) 2016-2026 Objectionary.com
 * SPDX-License-Identifier: MIT
 */
package org.eolang.wpa;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Is defect missing?
 *
 * @since 0.0.44
 */
final class DefectMissing implements Function<String, Boolean> {

    /**
     * Mapped defects.
     */
    private final Map<String, List<Integer>> defects;

    /**
     * Ctor.
     *
     * @param present Present defects
     */
    DefectMissing(final Map<String, List<Integer>> present) {
        this.defects = present;
    }

    @Override
    public Boolean apply(final String unlint) {
        final String[] split = unlint.split(":", -1);
        final String name = split[0];
        final List<Integer> lines = this.defects.get(name);
        final boolean missing;
        if (unlint.matches(String.format("%s:\\d+-\\d+", name))) {
            missing = lines == null || !lines.stream().allMatch(new UnlintInRange(unlint));
        } else if (split.length > 1) {
            missing = lines == null || !lines.contains(Integer.parseInt(split[1]));
        } else {
            missing = lines == null;
        }
        return missing;
    }
}
