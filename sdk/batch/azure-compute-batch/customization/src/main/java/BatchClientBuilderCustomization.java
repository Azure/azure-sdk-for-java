import com.azure.autorest.customization.Customization;
import com.azure.autorest.customization.LibraryCustomization;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.List;

public class BatchClientBuilderCustomization extends Customization {
    private static final List<String> REMOTE_PATH_OVERLOAD_CLASSES = Arrays.asList("AzureBlobFileSystemConfiguration",
        "AzureFileShareConfiguration", "CifsMountConfiguration", "NfsMountConfiguration", "ResourceFile");

    @Override
    public void customize(LibraryCustomization customization, Logger logger) {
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

        customization.getClass("com.azure.compute.batch.models", "FileProperties").customizeAst(ast ->
            ast.getAllContainedComments().forEach(comment -> comment.setContent(
                comment.getContent().replace("The length of the file.", "The length of the file in bytes."))));

        // Remote mount and resource file paths are not local file system paths, so do not expose Path overloads.
        for (String className : REMOTE_PATH_OVERLOAD_CLASSES) {
            customization.getClass("com.azure.compute.batch.models", className).customizeAst(ast -> {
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
            });
        }
    }
}
