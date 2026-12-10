// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.ai.projects;

import com.azure.ai.projects.models.CreateSkillVersionFromFilesBody;
import com.azure.ai.projects.models.SkillFileDetails;
import com.azure.ai.projects.models.SkillInlineContent;
import com.azure.core.exception.ResourceNotFoundException;
import com.azure.core.http.HttpClient;
import com.azure.core.util.BinaryData;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static com.azure.ai.projects.TestUtils.DISPLAY_NAME_WITH_ARGUMENTS;

public class SkillsAsyncClientTests extends ClientTestBase {

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void skillsCrud(HttpClient httpClient, AIProjectsServiceVersion serviceVersion) {
        SkillsAsyncClient client = getClientBuilder(httpClient, serviceVersion).buildSkillsAsyncClient();
        String skillName = testResourceNamer.randomName("java-skills-crud-async-", 48);

        try {
            StepVerifier.create(client
                .createSkillVersion(skillName, new SkillInlineContent("First revision", "Answer concisely."), null)
                .doOnNext(first -> Assertions.assertEquals(skillName, first.getName()))
                .then(client.createSkillVersion(skillName,
                    new SkillInlineContent("Second revision", "Answer in detail."), null))
                .flatMap(second -> {
                    Assertions.assertEquals(skillName, second.getName());
                    return client.updateSkill(skillName, second.getVersion()).doOnNext(updated -> {
                        Assertions.assertEquals(second.getVersion(), updated.getDefaultVersion());
                    });
                })
                .flatMap(updated -> client.getSkill(skillName).doOnNext(fetched -> {
                    Assertions.assertEquals(updated.getDefaultVersion(), fetched.getDefaultVersion());
                }))
                .flatMap(fetched -> client.getSkillVersion(skillName, fetched.getDefaultVersion()).doOnNext(version -> {
                    Assertions.assertEquals(fetched.getDefaultVersion(), version.getVersion());
                }))
                .flatMap(version -> client.listSkills().filter(skill -> skillName.equals(skill.getName())).next()))
                .assertNext(skill -> Assertions.assertEquals(skillName, skill.getName()))
                .verifyComplete();
        } finally {
            StepVerifier
                .create(client.deleteSkill(skillName)
                    .onErrorResume(ResourceNotFoundException.class, ignored -> Mono.empty()))
                .verifyComplete();
        }
    }

    @ParameterizedTest(name = DISPLAY_NAME_WITH_ARGUMENTS)
    @MethodSource("com.azure.ai.projects.TestUtils#getTestParameters")
    public void skillsPackageUploadDownload(HttpClient httpClient, AIProjectsServiceVersion serviceVersion)
        throws IOException {
        SkillsAsyncClient client = getClientBuilder(httpClient, serviceVersion).buildSkillsAsyncClient();
        String skillName = testResourceNamer.randomName("java-skills-upload-async-", 48);

        try {
            StepVerifier
                .create(client.createSkillVersionFromFiles(skillName, createSkillPackageBody(skillName))
                    .flatMap(imported -> {
                        Assertions.assertEquals(skillName, imported.getName());
                        return client.getSkill(imported.getName());
                    })
                    .flatMap(fetched -> {
                        Assertions.assertEquals(skillName, fetched.getName());
                        return client.getSkillContent(fetched.getName());
                    }))
                .assertNext(downloaded -> Assertions.assertTrue(downloaded.toBytes().length > 0))
                .verifyComplete();
        } finally {
            StepVerifier
                .create(client.deleteSkill(skillName)
                    .onErrorResume(ResourceNotFoundException.class, ignored -> Mono.empty()))
                .verifyComplete();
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
