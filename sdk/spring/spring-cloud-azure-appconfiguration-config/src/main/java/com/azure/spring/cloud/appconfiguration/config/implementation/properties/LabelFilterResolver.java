// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.cloud.appconfiguration.config.implementation.properties;

import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.EMPTY_LABEL;
import static com.azure.spring.cloud.appconfiguration.config.implementation.AppConfigurationConstants.LABEL_SEPARATOR;

import java.util.Arrays;
import java.util.List;

import org.springframework.util.StringUtils;

/**
 * Resolves configuration and feature flag labels in lowest-to-highest priority load order.
 */
final class LabelFilterResolver {

    private LabelFilterResolver() {
    }

    static String[] resolve(String labelFilter, List<String> profiles) {
        if (labelFilter == null && !profiles.isEmpty()) {
            return profiles.toArray(String[]::new);
        }
        if (!StringUtils.hasText(labelFilter)) {
            return new String[] { EMPTY_LABEL };
        }

        return Arrays.stream(labelFilter.split(LABEL_SEPARATOR, -1))
            .map(LabelFilterResolver::mapLabel)
            .toArray(String[]::new);
    }

    private static String mapLabel(String label) {
        return label.isEmpty() || EMPTY_LABEL.equals(label) ? EMPTY_LABEL : label.trim();
    }
}
