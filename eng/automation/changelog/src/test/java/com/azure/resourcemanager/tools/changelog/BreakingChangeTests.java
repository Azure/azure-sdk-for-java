package com.azure.resourcemanager.tools.changelog;

import com.azure.core.util.CoreUtils;
import com.azure.resourcemanager.tools.changelog.utils.BreakingChange;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.net.URL;

public class BreakingChangeTests {
    @Test
    public void testBreakingChange() {
        BreakingChange breakingChange = BreakingChange.onJavaClass("MyClass");
        breakingChange.setClassLevelChangeType(BreakingChange.Type.REMOVED);
        Assertions.assertEquals("#### `MyClass` was removed\n\n", breakingChange.getForChangelog());
        Assertions.assertEquals("`MyClass` was removed", breakingChange.getItems().iterator().next());

        String methodLevelContent = "`sku()` was removed";
        String methodLevelContent2 = "`tier()` was removed";
        breakingChange.addMethodLevelChange(methodLevelContent);
        breakingChange.addMethodLevelChange(methodLevelContent2);
        // test deduplicate
        breakingChange.addMethodLevelChange(methodLevelContent2);

        Assertions.assertEquals(2, breakingChange.getItems().size());
        Assertions.assertTrue(breakingChange.getForChangelog().contains("#### `MyClass` was modified"));
        Assertions.assertEquals("`MyClass`: `sku()` was removed", breakingChange.getItems().iterator().next());

        String stageLevelContent = "Required stage 3 was removed";
        breakingChange.addStageLevelChange(stageLevelContent);

        Assertions.assertEquals(3, breakingChange.getItems().size());
        Assertions.assertEquals("`MyClass`: Required stage 3 was removed", breakingChange.getItems().iterator().next());

        String fieldLevelContent = "`SWAGGER_LINK_JSON` was removed";
        breakingChange.addFieldLevelChange(fieldLevelContent);

        Assertions.assertEquals(4, breakingChange.getItems().size());
        // stage first, then field, then method
        java.util.Iterator<String> it = breakingChange.getItems().iterator();
        Assertions.assertEquals("`MyClass`: Required stage 3 was removed", it.next());
        Assertions.assertEquals("`MyClass`: `SWAGGER_LINK_JSON` was removed", it.next());
        Assertions.assertEquals("`MyClass`: `sku()` was removed", it.next());
        Assertions.assertEquals("`MyClass`: `tier()` was removed", it.next());
        Assertions.assertEquals("#### `MyClass` was modified\n\n"
            + "* Required stage 3 was removed\n"
            + "* `SWAGGER_LINK_JSON` was removed\n"
            + "* `sku()` was removed\n"
            + "* `tier()` was removed\n\n", breakingChange.getForChangelog());
    }

    @Test
    public void testClassTypeChangeDetails() {
        BreakingChange breakingChange = BreakingChange.onJavaClass("MyClass");
        breakingChange.addClassTypeChange("a class", "an interface");
        breakingChange.addClassTypeChange("a class", "an interface");
        breakingChange.addMethodLevelChange("`sku()` was removed");
        breakingChange.addFieldLevelChange("`VALUE` was removed");
        breakingChange.addStageLevelChange("Required stage 3 was removed");

        Assertions.assertEquals("#### `MyClass` was modified\n\n"
            + "* Changed from a class to an interface.\n"
            + "* Required stage 3 was removed\n"
            + "* `VALUE` was removed\n"
            + "* `sku()` was removed\n\n", breakingChange.getForChangelog());
        Assertions.assertEquals(java.util.Arrays.asList(
            "`MyClass`: changed from a class to an interface.",
            "`MyClass`: Required stage 3 was removed",
            "`MyClass`: `VALUE` was removed",
            "`MyClass`: `sku()` was removed"), breakingChange.getItems());
    }

    @Test
    public void testCompareJars() {
        URL oldJar = BreakingChangeTests.class.getResource("/old.jar");
        URL newJar = BreakingChangeTests.class.getResource("/new.jar");
        System.setProperty("OLD_JAR", oldJar.getFile());
        System.setProperty("NEW_JAR", newJar.getFile());
        JSONObject jsonObject = Main.getChangelog();

        JSONArray breakingChanges = (JSONArray) jsonObject.get("breakingChanges");
        String changelog = (String) jsonObject.get("changelog");
        Assertions.assertFalse(CoreUtils.isNullOrEmpty(changelog));
        Assertions.assertFalse(breakingChanges.isEmpty());
        Assertions.assertTrue(changelog.contains("* `withProperties(models.QuotaProperties)` was removed in stage 2"));
        Assertions.assertTrue(breakingChanges.toList().contains("`models.CurrentQuotaLimitBase$DefinitionStages`: Required stage 3 was added"));
        Assertions.assertTrue(breakingChanges.toList().contains("`models.CurrentQuotaLimitBase$DefinitionStages`: `withProperties(models.QuotaProperties)` was removed in stage 2"));
        Assertions.assertTrue(breakingChanges.toList().contains("`models.CurrentQuotaLimitBase$Definition`: `withProperties(models.QuotaProperties)` was removed"));
    }

    @Test
    public void testEnumFieldChange() {
        URL oldJar = BreakingChangeTests.class.getResource("/old-enum.jar");
        URL newJar = BreakingChangeTests.class.getResource("/new-enum.jar");
        System.setProperty("OLD_JAR", oldJar.getFile());
        System.setProperty("NEW_JAR", newJar.getFile());
        JSONObject jsonObject = Main.getChangelog();

        JSONArray breakingChanges = (JSONArray) jsonObject.get("breakingChanges");
        Assertions.assertFalse(breakingChanges.isEmpty());
        // Old fields SWAGGER_LINK_JSON, WADL_LINK_JSON, WSDL_LINK_XML, OPENAPI_LINK were removed
        Assertions.assertTrue(breakingChanges.toList().contains("`ExportResultFormat`: `SWAGGER_LINK_JSON` was removed"));
        Assertions.assertTrue(breakingChanges.toList().contains("`ExportResultFormat`: `WADL_LINK_JSON` was removed"));
        Assertions.assertTrue(breakingChanges.toList().contains("`ExportResultFormat`: `WSDL_LINK_XML` was removed"));
        Assertions.assertTrue(breakingChanges.toList().contains("`ExportResultFormat`: `OPENAPI_LINK` was removed"));
    }

    @Test
    public void testCompareIdenticalJars() {
        URL jar = BreakingChangeTests.class.getResource("/old-enum.jar");
        System.setProperty("OLD_JAR", jar.getFile());
        System.setProperty("NEW_JAR", jar.getFile());
        JSONObject jsonObject = Main.getChangelog();

        Assertions.assertTrue(jsonObject.getJSONArray("breakingChanges").isEmpty());
        Assertions.assertEquals("", jsonObject.getString("changelog"));
    }
}
