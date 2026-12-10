// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.ai.projects;

import com.azure.ai.projects.models.CreateSkillVersionFromFilesBody;
import com.azure.ai.projects.models.SkillDetails;
import com.azure.ai.projects.models.SkillFileDetails;
import com.azure.ai.projects.models.SkillInlineContent;
import com.azure.ai.projects.models.SkillVersion;
import com.azure.core.exception.ResourceNotFoundException;
import com.azure.core.http.HttpClient;
import com.azure.core.util.BinaryData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static com.azure.ai.projects.TestUtils.DISPLAY_NAME_WITH_ARGUMENTS;

public class SkillsClientTests extends ClientTestBase {

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void skillsCrud(HttpClient httpClient, AIProjectsServiceVersion serviceVersion) {
        SkillsClient client = getClientBuilder(httpClient, serviceVersion).buildSkillsClient();
        String skillName = testResourceNamer.randomName("java-skills-crud-", 48);

        try {
            SkillVersion first = client.createSkillVersion(skillName,
                new SkillInlineContent("First revision", "Answer concisely."), null);
            Assertions.assertEquals(skillName, first.getName());

            SkillVersion second = client.createSkillVersion(skillName,
                new SkillInlineContent("Second revision", "Answer in detail."), null);
            Assertions.assertEquals(skillName, second.getName());
            Assertions.assertNotEquals(first.getVersion(), second.getVersion());

            SkillDetails updated = client.updateSkill(skillName, second.getVersion());
            Assertions.assertEquals(second.getVersion(), updated.getDefaultVersion());

            SkillDetails fetched = client.getSkill(skillName);
            Assertions.assertEquals(second.getVersion(), fetched.getDefaultVersion());
            Assertions.assertEquals(second.getVersion(),
                client.getSkillVersion(skillName, fetched.getDefaultVersion()).getVersion());
            Assertions.assertTrue(client.listSkills().stream().anyMatch(skill -> skillName.equals(skill.getName())));
        } finally {
            try {
                client.deleteSkill(skillName);
            } catch (ResourceNotFoundException ignored) {
                // Creation may have failed before the skill existed.
            }
        }
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void skillsPackageUploadDownload(HttpClient httpClient, AIProjectsServiceVersion serviceVersion)
        throws IOException {
        SkillsClient client = getClientBuilder(httpClient, serviceVersion).buildSkillsClient();
        String skillName = testResourceNamer.randomName("java-skills-upload-", 48);

        try {
            SkillVersion imported
                = client.createSkillVersionFromFiles(skillName, createSkillPackageBody(skillName));
            Assertions.assertEquals(skillName, imported.getName());

            SkillDetails fetched = client.getSkill(imported.getName());
            Assertions.assertEquals(imported.getName(), fetched.getName());

            BinaryData downloaded = client.getSkillContent(fetched.getName());
            Assertions.assertTrue(downloaded.toBytes().length > 0);
        } finally {
            try {
                client.deleteSkill(skillName);
            } catch (ResourceNotFoundException ignored) {
                // Creation may have failed before the skill existed.
            }
        }
    }

    private static CreateSkillVersionFromFilesBody createSkillPackageBody(String skillName) throws IOException {
        String skillMarkdown = "---\n" + "name: " + skillName + "\n"
            + "description: Answers product support questions using company policy and product guidance.\n" + "---\n\n"
            + "You help answer product support questions using company policy and product guidance.\n";

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try (ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream)) {
            ZipEntry skillEntry = new ZipEntry("SKILL.md");
            skillEntry.setTime(0);
            zipOutputStream.putNextEntry(skillEntry);
            zipOutputStream.write(skillMarkdown.getBytes(StandardCharsets.UTF_8));
            zipOutputStream.closeEntry();
        }

        SkillFileDetails fileDetails
            = new SkillFileDetails(BinaryData.fromBytes(outputStream.toByteArray())).setFilename(skillName + ".zip");
        return new CreateSkillVersionFromFilesBody(Arrays.asList(fileDetails));
    }
}
