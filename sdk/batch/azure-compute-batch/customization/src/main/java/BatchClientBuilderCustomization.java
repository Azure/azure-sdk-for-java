import com.azure.autorest.customization.Customization;
import com.azure.autorest.customization.LibraryCustomization;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Map;

public class BatchClientBuilderCustomization extends Customization {
    @Override
    public void customize(LibraryCustomization customization, Logger logger) {
        for (String fileName : new ArrayList<>(customization.getRawEditor().getContents().keySet())) {
            if (!fileName.startsWith("src/main/java/com/azure/compute/batch/models/")
                || !fileName.endsWith(".java") || fileName.endsWith("/package-info.java")) {
                continue;
            }
            String className = fileName.substring(fileName.lastIndexOf('/') + 1, fileName.length() - 5);
            customization.getClass("com.azure.compute.batch.models", className).customizeAst(ast -> {
                ast.findAll(MethodDeclaration.class).forEach(method ->
                    method.setName(reviewedMethodName(className, method.getNameAsString())));
                if ("FileProperties".equals(className)) {
                    ast.getAllContainedComments().forEach(comment -> comment.setContent(
                        comment.getContent().replace("The length of the file.", "The length of the file in bytes.")));
                }
                if (hasRemotePathOverloads(className)) {
                    ast.findAll(ConstructorDeclaration.class).stream()
                        .filter(constructor -> constructor.getParameters().stream()
                            .anyMatch(parameter -> parameter.getTypeAsString().equals("Path")))
                        .forEach(ConstructorDeclaration::remove);
                    ast.findAll(MethodDeclaration.class).stream()
                        .filter(method -> method.getParameters().stream()
                            .anyMatch(parameter -> parameter.getTypeAsString().equals("Path")))
                        .forEach(MethodDeclaration::remove);
                    ast.getImports().removeIf(importDeclaration ->
                        importDeclaration.getNameAsString().equals("java.nio.file.Path")
                            || importDeclaration.getNameAsString().equals("java.util.Objects"));
                }
            });
        }

        customization.getClass("com.azure.compute.batch", "BatchClientBuilder").customizeAst(ast -> {
        // Add AzureNamedKeyCredentialTrait imports to BatchClientBuilder
        ast.addImport("com.azure.core.client.traits.AzureNamedKeyCredentialTrait");

            ast.getClassByName("BatchClientBuilder").ifPresent(clazz -> {
                NodeList<ClassOrInterfaceType> implementedTypes = clazz.getImplementedTypes();
                boolean hasKeyCredentialTrait = implementedTypes.stream()
                    .filter(implementedType -> implementedType.getNameAsString().equals("AzureNamedKeyCredentialTrait"))
                    .findFirst()
                    .isPresent();
                if (!hasKeyCredentialTrait) {
                    clazz.addImplementedType("AzureNamedKeyCredentialTrait<BatchClientBuilder>");
                }
            });
        });

        // API 2025-06-01 returns diskReadIOps/diskWriteIOps as strings; 2026-10-01 returns numbers.
        // JsonReader.getString() accepts both, and Long.parseLong keeps exact int64 precision.
        customization.getClass("com.azure.compute.batch.models", "BatchPoolResourceStatistics").customizeAst(ast ->
            ast.getClassByName("BatchPoolResourceStatistics").ifPresent(clazz ->
                clazz.getMethodsByName("fromJson").forEach(method ->
                    method.findAll(AssignExpr.class).forEach(assign -> {
                        String target = assign.getTarget().toString();
                        if ("diskReadIops".equals(target) || "diskWriteIops".equals(target)) {
                            assign.setValue(StaticJavaParser.parseExpression("Long.parseLong(reader.getString())"));
                        }
                    }))));

        customization.getClass("com.azure.compute.batch.models", "VMSizeProperties").customizeAst(ast ->
            ast.getClassByName("VMSizeProperties").ifPresent(clazz -> {
                clazz.getMethodsByName("getVCPUsAvailable").forEach(method -> method.setName("getVCpusAvailable"));
                clazz.getMethodsByName("setVCPUsAvailable").forEach(method -> method.setName("setVCpusAvailable"));
                clazz.getMethodsByName("getVCPUsPerCore").forEach(method -> method.setName("getVCpusPerCore"));
                clazz.getMethodsByName("setVCPUsPerCore").forEach(method -> method.setName("setVCpusPerCore"));
            }));

        customization.getClass("com.azure.compute.batch.models", "InboundEndpoint").customizeAst(ast ->
            ast.getClassByName("InboundEndpoint").ifPresent(clazz ->
                clazz.getMethodsByName("getPublicFQDN").forEach(method -> method.setName("getPublicFqdn"))));

        customization.getClass("com.azure.compute.batch.models", "BatchOsDisk").customizeAst(ast ->
            ast.getClassByName("BatchOsDisk").ifPresent(clazz -> {
                clazz.getMethodsByName("getEphemeralOSDiskSettings")
                    .forEach(method -> method.setName("getEphemeralOsDiskSettings"));
                clazz.getMethodsByName("setEphemeralOSDiskSettings")
                    .forEach(method -> method.setName("setEphemeralOsDiskSettings"));
            }));

        for (Map.Entry<String, String> entry
            : new ArrayList<>(customization.getRawEditor().getContents().entrySet())) {
            String fileName = entry.getKey();
            if (!fileName.endsWith(".java")) {
                continue;
            }

            String content = entry.getValue().replace("VMSizeProperties", "VmSizeProperties")
                .replace("IPTag", "IpTag").replace("IPFamily", "IpFamily");
            String renamedFileName = fileName.replace("VMSizeProperties.java", "VmSizeProperties.java")
                .replace("IPTag.java", "IpTag.java").replace("IPFamily.java", "IpFamily.java");
            if (!fileName.equals(renamedFileName)) {
                customization.getRawEditor().removeFile(fileName);
                customization.getRawEditor().addFile(renamedFileName, content);
            } else if (!content.equals(entry.getValue())) {
                customization.getRawEditor().replaceFile(fileName, content);
            }
        }

    }

    static boolean hasRemotePathOverloads(String className) {
        return "AzureBlobFileSystemConfiguration".equals(className) || "CifsMountConfiguration".equals(className)
            || "NfsMountConfiguration".equals(className) || "ResourceFile".equals(className)
            || "AzureFileShareConfiguration".equals(className);
    }

    static String reviewedMethodName(String className, String methodName) {
        if (!methodName.startsWith("get") && !methodName.startsWith("set")) {
            return methodName;
        }
        String prefix = methodName.substring(0, 3);
        String property = methodName.substring(3);
        if (property.endsWith("Info")) {
            return prefix + property.substring(0, property.length() - 4) + "Details";
        }
        switch (property) {
            case "CreationTime":
                return prefix + "CreatedAt";
            case "OcpCreationTime":
                return prefix + "OcpCreatedAt";
            case "LastModified":
                return prefix + "LastModifiedAt";
            case "StartTime":
                return "UploadBatchServiceLogsParameters".equals(className) ? methodName : prefix + "StartedAt";
            case "EndTime":
                return "UploadBatchServiceLogsParameters".equals(className) ? methodName : prefix + "EndedAt";
            case "ExpiryTime":
                return prefix + "ExpiresAt";
            case "StateTransitionTime":
                return prefix + "StateTransitionedAt";
            case "PreviousStateTransitionTime":
                return prefix + "PreviousStateTransitionedAt";
            case "AllocationStateTransitionTime":
                return prefix + "AllocationStateTransitionedAt";
            case "LastUpdateTime":
                return prefix + "LastUpdatedAt";
            case "LastRetryTime":
                return prefix + "LastRetriedAt";
            case "LastRequeueTime":
                return prefix + "LastRequeuedAt";
            case "NextRunTime":
                return prefix + "NextRunAt";
            case "LastBootTime":
                return prefix + "LastBootedAt";
            case "AllocationTime":
                return prefix + "AllocatedAt";
            case "Lang":
                return prefix + "Language";
            case "MountConfiguration":
                return prefix + "MountConfigurations";
            case "Timestamp":
                return "AutoScaleRun".equals(className) ? prefix + "LastEvaluatedAt" : methodName;
            case "ContentLength":
                return "FileProperties".equals(className) ? prefix + "ContentLengthInBytes" : methodName;
            default:
                return methodName;
        }
    }
}
