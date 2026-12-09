// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.core.util.ExpandableStringEnum;
import com.azure.storage.blob.implementation.models.BlobItemInternal;
import com.azure.storage.blob.implementation.models.BlobItemPropertiesInternal;
import com.azure.storage.blob.implementation.models.BlobName;
import com.azure.storage.blob.implementation.models.BlobTag;
import com.azure.storage.blob.implementation.models.BlobTags;
import com.azure.xml.XmlWriter;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drift guard between the code-generated ListBlobs model and the Arrow ListBlobs deserializer.
 * <p>
 * The generated {@link BlobItemInternal} and {@link BlobItemPropertiesInternal} models come from the service
 * specification and describe every property the service can return for a listed blob. The service uses the same names
 * for Arrow columns as for XML elements, so every element the generated model serializes must also be a column that
 * {@link ArrowBlobListDeserializer} knows how to read. When the specification adds a property and the models are
 * regenerated, this test fails until the deserializer is updated, rather than {@code listBlobs} failing at runtime once
 * the service starts sending the new column.
 * <p>
 * This test needs no Arrow fixture: the expected column names come from the generated model itself.
 */
public class ArrowBlobListColumnDriftTests {
    private static final OffsetDateTime SAMPLE_TIME = OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC);

    /*
     * XML element names whose Arrow column has a different name.
     */
    private static final Map<String, String> XML_TO_ARROW_NAME = new HashMap<>();

    /*
     * XML element names that have no Arrow column, with the reason.
     */
    private static final Map<String, String> NOT_IN_ARROW = new HashMap<>();

    static {
        XML_TO_ARROW_NAME.put("DestinationSnapshot", "CopyDestinationSnapshot");
        // Arrow has no IsPrefix column; prefix rows are identified by ResourceType = "blobprefix".
        XML_TO_ARROW_NAME.put("IsPrefix", "ResourceType");

        NOT_IN_ARROW.put("Expiry-Time",
            "Blob expiry is only supported on hierarchical namespace (HNS) accounts, and Arrow ListBlobs on an HNS"
                + " account currently fails with 409 FeatureNotYetSupportedForHierarchicalNamespaceAccounts. Revisit"
                + " if the service adds Arrow support for HNS accounts.");
    }

    @Test
    public void knownColumnsCoverEveryGeneratedListModelProperty() throws Exception {
        Set<String> elementNames = generatedElementNames();
        Set<String> knownColumns = ArrowBlobListDeserializer.knownColumns();

        List<String> missing = new ArrayList<>();
        for (String elementName : elementNames) {
            if (NOT_IN_ARROW.containsKey(elementName)) {
                continue;
            }
            String columnName = XML_TO_ARROW_NAME.getOrDefault(elementName, elementName);
            if (!knownColumns.contains(columnName)) {
                missing.add(elementName.equals(columnName) ? columnName : elementName + " (Arrow: " + columnName + ")");
            }
        }

        assertTrue(missing.isEmpty(),
            "The generated ListBlobs model has properties that the Arrow deserializer does" + " not handle: " + missing
                + ". Add each column to ArrowBlobListDeserializer (KNOWN_COLUMNS and readRow)"
                + " and regenerate the Arrow fixtures (see src/test/resources/arrow/README.md), or record it in"
                + " NOT_IN_ARROW or XML_TO_ARROW_NAME with the reason.");
    }

    @Test
    public void exclusionsAreNotStale() throws Exception {
        // Keeps the name mappings and exclusions honest: an entry for an element the model no longer has is dead.
        Set<String> elementNames = generatedElementNames();
        List<String> stale = new ArrayList<>();
        for (String elementName : XML_TO_ARROW_NAME.keySet()) {
            if (!elementNames.contains(elementName)) {
                stale.add(elementName);
            }
        }
        for (String elementName : NOT_IN_ARROW.keySet()) {
            if (!elementNames.contains(elementName)) {
                stale.add(elementName);
            }
        }

        assertTrue(stale.isEmpty(), "Entries no longer present in the generated ListBlobs model: " + stale);
    }

    /*
     * Sets every property of the generated models, serializes them to XML and returns the names of the elements
     * directly under <Blob> and <Properties>. Using the serializer, rather than a hand-maintained list, means a newly
     * generated property shows up here automatically.
     */
    private static Set<String> generatedElementNames() throws Exception {
        BlobItemInternal blob = populate(new BlobItemInternal());
        blob.setProperties(populate(new BlobItemPropertiesInternal()));

        ByteArrayOutputStream xml = new ByteArrayOutputStream();
        try (XmlWriter writer = XmlWriter.toStream(xml)) {
            blob.toXml(writer).flush();
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Element root
            = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.toByteArray())).getDocumentElement();

        Set<String> names = new LinkedHashSet<>();
        for (Node child = root.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            if ("Properties".equals(child.getNodeName())) {
                for (Node property = child.getFirstChild(); property != null; property = property.getNextSibling()) {
                    if (property.getNodeType() == Node.ELEMENT_NODE) {
                        names.add(property.getNodeName());
                    }
                }
            } else {
                names.add(child.getNodeName());
            }
        }
        return names;
    }

    private static <T> T populate(T model) throws Exception {
        for (Method setter : model.getClass().getMethods()) {
            if (!setter.getName().startsWith("set")
                || setter.getParameterCount() != 1
                || Modifier.isStatic(setter.getModifiers())) {
                continue;
            }
            Class<?> type = setter.getParameterTypes()[0];
            if (type == BlobItemPropertiesInternal.class) {
                continue;
            }
            setter.invoke(model, sampleValue(setter, type));
        }
        return model;
    }

    private static Object sampleValue(Method setter, Class<?> type) throws Exception {
        if (type == String.class) {
            return "value";
        } else if (type == Boolean.class || type == boolean.class) {
            return Boolean.TRUE;
        } else if (type == Long.class || type == long.class) {
            return 1L;
        } else if (type == Integer.class || type == int.class) {
            return 1;
        } else if (type == OffsetDateTime.class) {
            return SAMPLE_TIME;
        } else if (type == byte[].class) {
            return new byte[] { 1 };
        } else if (type == Map.class) {
            return Collections.singletonMap("key", "value");
        } else if (type == BlobName.class) {
            return new BlobName().setContent("name");
        } else if (type == BlobTags.class) {
            return new BlobTags().setBlobTagSet(Collections.singletonList(new BlobTag().setKey("k").setValue("v")));
        } else if (ExpandableStringEnum.class.isAssignableFrom(type)) {
            return type.getMethod("fromString", String.class).invoke(null, "value");
        } else if (type.isEnum()) {
            return type.getEnumConstants()[0];
        }
        throw new AssertionError("No sample value for " + type.getName() + " used by " + setter + ". Add one to "
            + "sampleValue so the property is serialized and checked.");
    }
}
