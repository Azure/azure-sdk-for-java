// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import com.azure.autorest.customization.Customization;
import com.azure.autorest.customization.Editor;
import com.azure.autorest.customization.LibraryCustomization;
import com.azure.autorest.customization.PackageCustomization;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.Name;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.ast.modules.ModuleDirective;
import com.github.javaparser.ast.modules.ModuleExportsDirective;
import com.github.javaparser.ast.modules.ModuleOpensDirective;
import com.github.javaparser.ast.modules.ModuleRequiresDirective;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.TryStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.ast.type.UnknownType;
import com.github.javaparser.javadoc.Javadoc;
import com.github.javaparser.javadoc.description.JavadocDescription;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Customization class for Queue Storage.
 */
public class QueueStorageCustomizations extends Customization {
    private static final String PKG_ROOT = "src/main/java/com/azure/storage/queue/";

    private static final String MODELS_PACKAGE = "com.azure.storage.queue.models";

    private static final String IMPL_PACKAGE = "com.azure.storage.queue.implementation";

    // Models that shipped as @Fluent (public no-arg ctor + setters) before the TypeSpec migration. With
    // required-fields-as-ctor-args:true these regenerate as @Immutable with a required-args ctor and no setters -- a
    // breaking change. restoreFluentModels restores the shipped fluent shape per-model. Expand this list from the
    // RevApi "method removed" report.
    private static final List<String> FLUENT_MODELS_TO_RESTORE = Arrays.asList(
        "QueueRetentionPolicy", "QueueMetrics", "QueueCorsRule", "QueueAnalyticsLogging", "QueueSignedIdentifier",
        "GeoReplication", "QueueItem", "QueueServiceStatistics", "SendMessageResult", "UserDelegationKey");

    // The generator emits three layers of code:
    //   1. implementation/*Impl: raw REST operations. Kept.
    //   2. Per-operation-group convenience clients: typed WithResponse methods over the Impl layer. Kept, but moved
    //      into the implementation package (see CONVENIENCE_CLIENTS_TO_RELOCATE).
    //   3. Top-level builder: deleted (this list).
    // The public API is the hand-written Queue* clients and builders, so layer 3 would only duplicate it. The list also
    // deletes the generated service version enum, as the hand-written QueueServiceVersion is the public one.
    private static final List<String> GENERATED_CLIENTS_TO_REMOVE
        = Arrays.asList("AzureQueueStorageBuilder", "QueuesServiceVersion");

    // Per-operation-group convenience clients emitted by typespec-java. See relocateConvenienceClientsToImplementation.
    private static final List<String> CONVENIENCE_CLIENTS_TO_RELOCATE = Arrays.asList(
        "ServiceClient", "ServiceAsyncClient",
        "QueueClient", "QueueAsyncClient",
        "MessagesClient", "MessagesAsyncClient",
        "MessageIdsClient", "MessageIdsAsyncClient");

    private static final String MODULE_INFO_PATH = "src/main/java/module-info.java";

    // Directives the hand-written code needs that the generated module-info doesn't declare: the storage-common
    // dependency, the hand-written public sas package, and the implementation package azure-core reflects on.
    private static final List<String> MODULE_INFO_DIRECTIVES = Arrays.asList(
        "requires transitive com.azure.storage.common;",
        "exports com.azure.storage.queue.sas;",
        "opens com.azure.storage.queue.implementation to com.azure.core;");

    private static final List<Class<?>> DIRECTIVE_ORDER
        = Arrays.asList(ModuleRequiresDirective.class, ModuleExportsDirective.class, ModuleOpensDirective.class);

    // Generated implementation classes typed to the generated QueuesServiceVersion enum, which is deleted (above) in
    // favor of the hand-written public QueueServiceVersion. These are retyped to QueueServiceVersion after generation.
    private static final List<String> IMPLS_USING_SERVICE_VERSION
        = Arrays.asList("AzureQueueStorageImpl", "ServicesImpl", "QueuesImpl", "MessagesImpl", "MessageIdsImpl");

    @Override
    public void customize(LibraryCustomization customization, Logger logger) {
        removeGeneratedConvenienceClients(customization, logger);

        patchModuleInfo(customization);

        relocateConvenienceClientsToImplementation(customization, logger);

        retypeServiceVersionToQueueServiceVersion(customization, logger);

        restoreFluentModels(customization, logger);

        restoreQueueStorageErrorJson(customization, logger);

        updateImplToMapInternalException(customization.getPackage(IMPL_PACKAGE));
    }

    /**
     * Deletes the generated builder and service version so the shipped public surface is limited to the hand-written
     * Queue* clients. The generated {@code implementation/*Impl} operation layer and the relocated convenience clients
     * are retained.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void removeGeneratedConvenienceClients(LibraryCustomization customization, Logger logger) {
        for (String className : GENERATED_CLIENTS_TO_REMOVE) {
            String path = PKG_ROOT + className + ".java";
            customization.getRawEditor().removeFile(path);
            logger.info("Removed generated client file: {}", path);
        }
    }

    /**
     * Adds the directives the hand-written code needs to the generated {@code module-info.java}, keeping everything
     * the generator declares, and keeps the directives grouped by kind.
     *
     * @param customization The library customization.
     */
    private static void patchModuleInfo(LibraryCustomization customization) {
        Editor editor = customization.getRawEditor();
        CompilationUnit ast = StaticJavaParser.parse(editor.getFileContent(MODULE_INFO_PATH));
        ast.getModule().ifPresent(module -> {
            NodeList<ModuleDirective> directives = module.getDirectives();
            MODULE_INFO_DIRECTIVES.stream()
                .map(StaticJavaParser::parseModuleDirective)
                .filter(directive -> !directives.contains(directive))
                .forEach(directives::add);
            directives.sort(Comparator.comparingInt(directive -> DIRECTIVE_ORDER.indexOf(directive.getClass())));
        });
        // JavaParser doesn't print the comments ahead of a module declaration, so carry the license header over.
        String header = ast.getOrphanComments()
            .stream()
            .map(comment -> comment.toString().trim())
            .collect(Collectors.joining(System.lineSeparator()));
        editor.replaceFile(MODULE_INFO_PATH, header + System.lineSeparator() + System.lineSeparator() + ast);
    }

    /**
     * Moves each generated convenience client into the {@code implementation} package and renames it with an
     * {@code Internal} suffix, e.g. {@code MessagesClient} becomes {@code QueueMessagesClientInternal}.
     * <p>
     * These clients provide the typed {@code WithResponse} methods (for example
     * {@code ResponseBase<QueuesGetAccessPolicyHeaders, SignedIdentifiers> getAccessPolicyWithResponse(...)}) that the
     * hand-written {@code Queue*} clients delegate to. Moving them:
     * <ul>
     * <li>keeps them out of the public API, because {@code implementation} is not exported;</li>
     * <li>avoids a name clash between the generated and hand-written {@code QueueClient}/{@code QueueAsyncClient}.</li>
     * </ul>
     * Each moved class also gets a public constructor, because the hand-written clients now call it from another
     * package, and loses its {@code @ServiceClient} annotation, because the builder it refers to is deleted.
     * <p>
     * Only the typed {@code WithResponse} methods (and the package-private protocol methods they call) are kept. The
     * emitter also generates two overloads per operation that return just the response body. The hand-written clients
     * can't use them: they build their own {@code RequestOptions}, so a request can't be scoped to its resource path or
     * given a {@code Context}, and they drop the response headers and status the public {@code WithResponse} APIs
     * return.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void relocateConvenienceClientsToImplementation(LibraryCustomization customization, Logger logger) {
        Editor editor = customization.getRawEditor();
        for (String className : CONVENIENCE_CLIENTS_TO_RELOCATE) {
            String newName = internalClientName(className);
            String oldPath = PKG_ROOT + className + ".java";
            CompilationUnit ast = StaticJavaParser.parse(editor.getFileContent(oldPath));
            ClassOrInterfaceDeclaration clazz = ast.getClassByName(className)
                .orElseThrow(() -> new IllegalStateException("Generated client " + className + " not found."));

            // Rename the existing declaration rather than replacing it, which would detach the license header.
            ast.getPackageDeclaration().ifPresent(declaration -> declaration.setName(IMPL_PACKAGE));
            // The builder @ServiceClient refers to is deleted. The class named ServiceClient refers to the annotation
            // by its fully qualified name to avoid the name clash, so match on the simple name.
            clazz.getAnnotations().removeIf(annotation -> "ServiceClient".equals(annotation.getName().getIdentifier()));
            ast.getImports().removeIf(i -> "com.azure.core.annotation.ServiceClient".equals(i.getNameAsString()));
            clazz.getConstructors().forEach(constructor -> constructor.setModifiers(Modifier.Keyword.PUBLIC));
            List<MethodDeclaration> bodyOnlyOverloads = clazz.getMethods()
                .stream()
                .filter(method -> method.isPublic() && !method.getNameAsString().endsWith("WithResponse"))
                .collect(Collectors.toList());
            bodyOnlyOverloads.forEach(MethodDeclaration::remove);
            renameType(ast, className, newName);
            removeUnusedImports(ast);

            editor.removeFile(oldPath);
            editor.addFile(PKG_ROOT + "implementation/" + newName + ".java", ast.toString());
            logger.info("Relocated convenience client {} -> implementation/{}, removing {} body-only overloads",
                className, newName, bodyOnlyOverloads.size());
        }
    }

    /**
     * Renames a type: its declaration and every reference to it, imports, and mentions of it in comments.
     *
     * @param ast The compilation unit to update.
     * @param oldName The simple name of the type to rename.
     * @param newName The new simple name.
     */
    private static void renameType(CompilationUnit ast, String oldName, String newName) {
        ast.findAll(SimpleName.class, name -> oldName.equals(name.getIdentifier()))
            .forEach(name -> name.setIdentifier(newName));
        ast.findAll(Name.class, name -> oldName.equals(name.getIdentifier()))
            .forEach(name -> name.setIdentifier(newName));
        Pattern mention = Pattern.compile("\\b" + Pattern.quote(oldName) + "\\b");
        ast.getAllComments()
            .forEach(comment -> comment.setContent(mention.matcher(comment.getContent()).replaceAll(newName)));
    }

    /**
     * Removes the single-type imports a compilation unit no longer mentions, for example after removing methods.
     *
     * @param ast The compilation unit to update.
     */
    private static void removeUnusedImports(CompilationUnit ast) {
        String types = ast.getTypes().stream().map(Node::toString).collect(Collectors.joining(System.lineSeparator()));
        ast.getImports()
            .removeIf(i -> !i.isAsterisk()
                && !Pattern.compile("\\b" + Pattern.quote(i.getName().getIdentifier()) + "\\b").matcher(types).find());
    }

    /**
     * Maps a generated convenience client name to its internal name: the hand-written {@code Queue*} naming with an
     * {@code Internal} suffix. E.g. {@code ServiceClient} -> {@code QueueServiceClientInternal},
     * {@code MessageIdsAsyncClient} -> {@code QueueMessageIdsAsyncClientInternal}, {@code QueueClient} ->
     * {@code QueueClientInternal}.
     *
     * @param generatedName The generated convenience client name.
     * @return The internal client name.
     */
    private static String internalClientName(String generatedName) {
        String withQueuePrefix = generatedName.startsWith("Queue") ? generatedName : "Queue" + generatedName;
        return withQueuePrefix + "Internal";
    }

    /**
     * Retypes the generated {@code implementation/*Impl} classes from the generated {@code QueuesServiceVersion} enum
     * (deleted by {@link #removeGeneratedConvenienceClients}) to the hand-written public
     * {@code com.azure.storage.queue.QueueServiceVersion}. Both enums live in {@code com.azure.storage.queue} and share
     * the same shape ({@code implements ServiceVersion}, {@code getVersion()}, {@code getLatest()}), so replacing the
     * type token is safe; it also aligns the impl constructors with the {@code QueueServiceVersion} the hand-written
     * builders pass.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void retypeServiceVersionToQueueServiceVersion(LibraryCustomization customization, Logger logger) {
        PackageCustomization implPackage = customization.getPackage(IMPL_PACKAGE);
        Editor editor = customization.getRawEditor();
        for (String implName : IMPLS_USING_SERVICE_VERSION) {
            if (editor.getFileContent(PKG_ROOT + "implementation/" + implName + ".java")
                .contains("QueuesServiceVersion")) {
                implPackage.getClass(implName)
                    .customizeAst(ast -> renameType(ast, "QueuesServiceVersion", "QueueServiceVersion"));
                logger.info("Retyped QueuesServiceVersion -> QueueServiceVersion in {}", implName);
            }
        }
    }

    /**
     * Restores the "fluent" shape of models that shipped as {@code @Fluent} (public no-arg constructor + setters)
     * before the TypeSpec migration. With {@code required-fields-as-ctor-args: true} these regenerate as
     * {@code @Immutable} with a required-args constructor and no setters -- a breaking change. Each named model is
     * converted back through the JavaParser AST: {@code @Immutable} becomes {@code @Fluent}, {@code final} is removed
     * from instance fields, a public no-arg constructor is added, a public fluent setter is added for each field, and
     * the generated required-args constructor is made private (it is not part of the shipped API; {@code fromXml},
     * which is left untouched, still uses it).
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void restoreFluentModels(LibraryCustomization customization, Logger logger) {
        PackageCustomization models = customization.getPackage(MODELS_PACKAGE);
        for (String modelName : FLUENT_MODELS_TO_RESTORE) {
            restoreFluentModel(models, modelName, logger);
        }
    }

    private static void restoreFluentModel(PackageCustomization models, String modelName, Logger logger) {
        models.getClass(modelName).customizeAst(ast -> {
            ast.getClassByName(modelName).ifPresent(clazz -> {
                // @Immutable -> @Fluent
                clazz.getAnnotationByName("Immutable").ifPresent(annotation -> annotation.remove());
                if (!clazz.isAnnotationPresent("Fluent")) {
                    clazz.addMarkerAnnotation("Fluent");
                }

                NodeList<BodyDeclaration<?>> members = clazz.getMembers();

                // Ensure a public no-arg constructor exists, positioned as the first constructor (right after the
                // fields) to match the shipped layout. Widen an existing private no-arg ctor in place, otherwise
                // insert a new one ahead of the generated required-args constructor.
                boolean hasNoArgConstructor = clazz.getConstructors().stream()
                    .anyMatch(ctor -> ctor.getParameters().isEmpty());
                // The emitter makes the required-args constructor public on input models; the shipped fluent models
                // only expose the no-arg constructor, so keep it private (fromXml still uses it).
                clazz.getConstructors().stream()
                    .filter(ctor -> !ctor.getParameters().isEmpty())
                    .forEach(ctor -> ctor.setModifiers(Modifier.Keyword.PRIVATE));
                if (hasNoArgConstructor) {
                    clazz.getConstructors().stream()
                        .filter(ctor -> ctor.getParameters().isEmpty())
                        .forEach(ctor -> ctor.setModifiers(Modifier.Keyword.PUBLIC));
                } else {
                    ConstructorDeclaration noArgConstructor = new ConstructorDeclaration();
                    noArgConstructor.setName(modelName);
                    noArgConstructor.setModifiers(Modifier.Keyword.PUBLIC);
                    noArgConstructor.setBody(StaticJavaParser.parseBlock("{}"));
                    noArgConstructor.addMarkerAnnotation("Generated");
                    noArgConstructor.setJavadocComment(new Javadoc(
                        JavadocDescription.parseText("Creates an instance of " + modelName + " class.")));
                    members.add(indexOfFirstConstructor(members), noArgConstructor);
                }

                // Un-finalize instance fields and add a fluent setter immediately after each field's getter, so the
                // getter/setter pairs sit together as they did in the shipped model.
                clazz.getFields().stream()
                    .filter(field -> !field.isStatic())
                    .forEach(field -> {
                        field.removeModifier(Modifier.Keyword.FINAL);
                        VariableDeclarator variable = field.getVariable(0);
                        String fieldName = variable.getNameAsString();
                        String setterName
                            = "set" + Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
                        if (!clazz.getMethodsByName(setterName).isEmpty()) {
                            return;
                        }

                        // The setter takes the getter's type. For dates the service sends in RFC 1123 format the
                        // field is a DateTimeRfc1123 while the getter returns an OffsetDateTime, so convert.
                        int getterIndex = indexOfGetter(members, fieldName);
                        Type setterType = getterIndex >= 0
                            ? ((MethodDeclaration) members.get(getterIndex)).getType().clone()
                            : variable.getType().clone();
                        String value = "DateTimeRfc1123".equals(variable.getTypeAsString())
                            && !"DateTimeRfc1123".equals(setterType.asString())
                                ? fieldName + " == null ? null : new DateTimeRfc1123(" + fieldName + ")"
                                : fieldName;

                        MethodDeclaration setter = new MethodDeclaration();
                        setter.setName(setterName);
                        setter.setModifiers(Modifier.Keyword.PUBLIC);
                        setter.setType(modelName);
                        setter.addParameter(setterType, fieldName);
                        setter.setBody(StaticJavaParser.parseBlock(
                            "{ this." + fieldName + " = " + value + "; return this; }"));
                        setter.addMarkerAnnotation("Generated");
                        setter.setJavadocComment(new Javadoc(
                            JavadocDescription.parseText("Set the " + fieldName + " property."))
                            .addBlockTag("param", fieldName, "the " + fieldName + " value to set.")
                            .addBlockTag("return", "the " + modelName + " object itself."));

                        if (getterIndex >= 0) {
                            members.add(getterIndex + 1, setter);
                        } else {
                            members.add(setter);
                        }
                    });
            });
            logger.info("Restored fluent shape for model: {}", modelName);
        });
    }

    private static int indexOfFirstConstructor(NodeList<BodyDeclaration<?>> members) {
        for (int i = 0; i < members.size(); i++) {
            if (members.get(i) instanceof ConstructorDeclaration) {
                return i;
            }
        }
        return -1;
    }

    private static int indexOfGetter(NodeList<BodyDeclaration<?>> members, String fieldName) {
        String capitalized = Character.toUpperCase(fieldName.charAt(0)) + fieldName.substring(1);
        String getterName = "get" + capitalized;
        String booleanGetterName = "is" + capitalized;
        for (int i = 0; i < members.size(); i++) {
            BodyDeclaration<?> member = members.get(i);
            if (member instanceof MethodDeclaration) {
                String name = ((MethodDeclaration) member).getNameAsString();
                if (name.equals(getterName) || name.equals(booleanGetterName)) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Restores JSON deserialization on the internal {@code QueueStorageError}. The emitter generates a model as either
     * {@code XmlSerializable} or {@code JsonSerializable}, never both, so the XML-only error model would fall back to
     * azure-core's reflective Jackson deserializer for a JSON error body. On the module path Jackson cannot access
     * {@code implementation.models} (it is opened only to {@code com.azure.core}), so the error would surface as a
     * plain {@code HttpResponseException}/{@code RuntimeException} instead of {@code QueueStorageException}. The
     * pre-migration model implemented both interfaces; this restores that, accepting both the bare and the
     * {@code {"error": {...}}}-wrapped forms. Each field is read under its own camel-case name, as the pre-migration
     * model read it, so fields the spec adds are picked up automatically. {@code toJson} writes the same names; it is
     * required by {@code JsonSerializable} but the error model is never serialized to JSON.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void restoreQueueStorageErrorJson(LibraryCustomization customization, Logger logger) {
        customization.getClass("com.azure.storage.queue.implementation.models", "QueueStorageError")
            .customizeAst(ast -> ast.getClassByName("QueueStorageError").ifPresent(clazz -> {
                ast.addImport("com.azure.json.JsonReader");
                ast.addImport("com.azure.json.JsonSerializable");
                ast.addImport("com.azure.json.JsonToken");
                ast.addImport("com.azure.json.JsonWriter");
                ast.addImport("java.io.IOException");
                clazz.addImplementedType("JsonSerializable<QueueStorageError>");

                List<VariableDeclarator> fields = clazz.getFields()
                    .stream()
                    .filter(field -> !field.isStatic())
                    .map(field -> field.getVariable(0))
                    .collect(Collectors.toList());

                addToJson(clazz, fields);
                addFromJson(clazz);
                addReadQueueStorageError(clazz, fields);
                logger.info("Restored JSON deserialization on QueueStorageError");
            }));
    }

    /**
     * Adds {@code toJson}, which writes each field under its own name.
     *
     * @param clazz The QueueStorageError class.
     * @param fields The instance fields of QueueStorageError.
     */
    private static void addToJson(ClassOrInterfaceDeclaration clazz, List<VariableDeclarator> fields) {
        BlockStmt body = new BlockStmt().addStatement("jsonWriter.writeStartObject();");
        fields.forEach(field -> body.addStatement(jsonWriteStatement(field)));
        body.addStatement("return jsonWriter.writeEndObject();");

        MethodDeclaration toJson = clazz.addMethod("toJson", Modifier.Keyword.PUBLIC);
        toJson.setType("JsonWriter");
        toJson.addParameter("JsonWriter", "jsonWriter");
        toJson.addThrownException(StaticJavaParser.parseClassOrInterfaceType("IOException"));
        toJson.addMarkerAnnotation("Override");
        toJson.setBody(body);
    }

    /**
     * Adds {@code fromJson}, which accepts the error either as the object itself or wrapped in an {@code "error"}
     * node, and reads it with {@code readQueueStorageError}.
     *
     * @param clazz The QueueStorageError class.
     */
    private static void addFromJson(ClassOrInterfaceDeclaration clazz) {
        MethodDeclaration fromJson = clazz.addMethod("fromJson", Modifier.Keyword.PUBLIC, Modifier.Keyword.STATIC);
        fromJson.setType("QueueStorageError");
        fromJson.addParameter("JsonReader", "jsonReader");
        fromJson.addThrownException(StaticJavaParser.parseClassOrInterfaceType("IOException"));
        fromJson.setBody(StaticJavaParser.parseBlock(String.join("\n",
            "{",
            "    return jsonReader.readObject(reader -> {",
            "        // The error may be the object itself or wrapped in an \"error\" node.",
            "        JsonReader bufferedReader = reader.bufferObject();",
            "        bufferedReader.nextToken();",
            "        while (bufferedReader.nextToken() != JsonToken.END_OBJECT) {",
            "            String fieldName = bufferedReader.getFieldName();",
            "            bufferedReader.nextToken();",
            "            if (\"error\".equals(fieldName)) {",
            "                return readQueueStorageError(bufferedReader);",
            "            }",
            "            bufferedReader.skipChildren();",
            "        }",
            "        return readQueueStorageError(bufferedReader.reset());",
            "    });",
            "}")));
        fromJson.setJavadocComment(new Javadoc(
            JavadocDescription.parseText("Reads an instance of QueueStorageError from the JsonReader."))
            .addBlockTag("param", "jsonReader", "The JsonReader being read.")
            .addBlockTag("return", "An instance of QueueStorageError if the JsonReader was pointing to an "
                + "instance of it, or null if it was pointing to JSON null.")
            .addBlockTag("throws", "IOException", "If an error occurs while reading the QueueStorageError."));
    }

    /**
     * Adds {@code readQueueStorageError}, which reads each field by name and skips anything else.
     *
     * @param clazz The QueueStorageError class.
     * @param fields The instance fields of QueueStorageError.
     */
    private static void addReadQueueStorageError(ClassOrInterfaceDeclaration clazz, List<VariableDeclarator> fields) {
        BlockStmt readObject = StaticJavaParser.parseBlock(String.join("\n",
            "{",
            "    QueueStorageError deserialized = new QueueStorageError();",
            "    while (reader.nextToken() != JsonToken.END_OBJECT) {",
            "        String fieldName = reader.getFieldName();",
            "        reader.nextToken();",
            "    }",
            "    return deserialized;",
            "}"));
        readObject.findFirst(WhileStmt.class).get().getBody().asBlockStmt().addStatement(readFieldStatement(fields));

        MethodDeclaration readQueueStorageError = clazz.addMethod("readQueueStorageError", Modifier.Keyword.PRIVATE,
            Modifier.Keyword.STATIC);
        readQueueStorageError.setType("QueueStorageError");
        readQueueStorageError.addParameter("JsonReader", "jsonReader");
        readQueueStorageError.addThrownException(StaticJavaParser.parseClassOrInterfaceType("IOException"));
        readQueueStorageError.setBody(new BlockStmt().addStatement(new ReturnStmt(new MethodCallExpr(
            new NameExpr("jsonReader"), "readObject",
            new NodeList<>(new LambdaExpr(new Parameter(new UnknownType(), "reader"), readObject))))));
    }

    /**
     * Builds the if/else-if chain that reads the current JSON field into the matching QueueStorageError field, and
     * skips the value of any other field.
     *
     * @param fields The instance fields of QueueStorageError.
     * @return The statement reading one JSON field.
     */
    private static Statement readFieldStatement(List<VariableDeclarator> fields) {
        Statement readField = StaticJavaParser.parseBlock("{ reader.skipChildren(); }");
        for (int i = fields.size() - 1; i >= 0; i--) {
            String name = fields.get(i).getNameAsString();
            readField = new IfStmt(StaticJavaParser.parseExpression("\"" + name + "\".equals(fieldName)"),
                new BlockStmt().addStatement("deserialized." + name + " = " + jsonReadExpression(fields.get(i)) + ";"),
                readField);
        }
        return readField;
    }

    // Writes a QueueStorageError field: strings directly, and expandable string enums by their value.
    private static String jsonWriteStatement(VariableDeclarator field) {
        String name = field.getNameAsString();
        String value = "String".equals(field.getTypeAsString())
            ? "this." + name
            : "this." + name + " == null ? null : this." + name + ".toString()";
        return "jsonWriter.writeStringField(\"" + name + "\", " + value + ");";
    }

    // Reads a QueueStorageError field, the counterpart of jsonWriteStatement.
    private static String jsonReadExpression(VariableDeclarator field) {
        return "String".equals(field.getTypeAsString())
            ? "reader.getString()"
            : field.getTypeAsString() + ".fromString(reader.getString())";
    }

    /**
     * Maps the generated {@code QueueStorageErrorException} to the public {@code QueueStorageException} in each
     * implementation class that calls the service. Methods returning {@code Mono} get
     * {@code .onErrorMap(QueueStorageErrorException.class, ModelHelper::mapToQueueStorageException)}; the others have
     * their body wrapped in a try-catch that rethrows {@code ModelHelper.mapToQueueStorageException(e)}.
     * {@code getServiceVersion()} is skipped, as it only returns a field.
     *
     * @param implPackage The implementation package.
     */
    private static void updateImplToMapInternalException(PackageCustomization implPackage) {
        List<String> implsToUpdate = Arrays.asList("MessageIdsImpl", "MessagesImpl", "QueuesImpl", "ServicesImpl");
        for (String implToUpdate : implsToUpdate) {
            implPackage.getClass(implToUpdate).customizeAst(ast -> {
                ast.addImport("com.azure.storage.queue.implementation.util.ModelHelper");
                ast.addImport("com.azure.storage.queue.implementation.models.QueueStorageErrorException");
                ast.getClassByName(implToUpdate).ifPresent(clazz -> {
                    clazz.getMethods().forEach(methodDeclaration -> {
                        if (methodDeclaration.getNameAsString().equals("getServiceVersion")) {
                            return;
                        }

                        if (methodDeclaration.getType().asString().startsWith("Mono<")) {
                            addErrorMappingToAsyncMethod(methodDeclaration);
                        } else {
                            addErrorMappingToSyncMethod(methodDeclaration);
                        }
                    });
                });
            });
        }
    }

    private static void addErrorMappingToAsyncMethod(MethodDeclaration method) {
        BlockStmt body = method.getBody().get();
        ReturnStmt returnStmt = body.getStatement(body.getStatements().size() - 1).asReturnStmt();
        MethodCallExpr onErrorMap = StaticJavaParser
            .parseExpression("x.onErrorMap(QueueStorageErrorException.class, ModelHelper::mapToQueueStorageException)")
            .asMethodCallExpr();
        onErrorMap.setScope(returnStmt.getExpression().get());
        returnStmt.setExpression(onErrorMap);
    }

    private static void addErrorMappingToSyncMethod(MethodDeclaration method) {
        // The whole method body becomes the try block.
        BlockStmt tryBlock = method.getBody().get();
        BlockStmt catchBlock = new BlockStmt(new NodeList<>(StaticJavaParser.parseStatement(
            "throw ModelHelper.mapToQueueStorageException(internalException);")));
        Parameter catchParameter = new Parameter().setType("QueueStorageErrorException")
            .setName("internalException");
        CatchClause catchClause = new CatchClause(catchParameter, catchBlock);
        TryStmt tryCatchMap = new TryStmt(tryBlock, new NodeList<>(catchClause), null);

        method.setBody(new BlockStmt(new NodeList<>(tryCatchMap)));
    }
}
