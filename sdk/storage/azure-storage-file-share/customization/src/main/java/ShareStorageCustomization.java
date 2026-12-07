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
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.Name;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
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
import com.github.javaparser.ast.type.UnknownType;
import com.github.javaparser.javadoc.Javadoc;
import com.github.javaparser.javadoc.description.JavadocDescription;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Customization class for File Share Storage.
 */
public class ShareStorageCustomization extends Customization {
    private static final String PKG_ROOT = "src/main/java/com/azure/storage/file/share/";

    private static final String MODELS_PACKAGE = "com.azure.storage.file.share.models";

    // Models that shipped as @Fluent (public no-arg ctor + setters) before the TypeSpec migration. With
    // required-fields-as-ctor-args:true (which must stay true so new models keep required params on the ctor) these
    // regenerate as @Immutable with a required-args ctor and no setters -- a breaking change. restoreFluentModels
    // restores the shipped fluent shape per-model. Expand this list from the RevApi "method removed" report.
    private static final List<String> FLUENT_MODELS_TO_RESTORE = Arrays.asList(
        "FileRange", "ClearRange", "ShareCorsRule", "ShareFileRangeList", "ShareMetrics", "ShareRetentionPolicy",
        "ShareSignedIdentifier", "UserDelegationKey");

    // The generator emits three layers of code:
    //   1. implementation/*Impl: raw REST operations. Kept.
    //   2. Per-resource convenience clients: typed WithResponse methods over the Impl layer. Kept, but moved into the
    //      implementation package (see CONVENIENCE_CLIENTS_TO_RELOCATE).
    //   3. Top-level builder: deleted (this list).
    // The public API is the hand-written Share* clients and builders, so layer 3 would only duplicate it. The list
    // also deletes the generated service version enum, as the hand-written ShareServiceVersion is the public one.
    private static final List<String> GENERATED_CLIENTS_TO_REMOVE
        = Arrays.asList("AzureFileStorageBuilder", "FileServiceVersion");

    // Per-resource convenience clients emitted by typespec-java. They carry the typed WithResponse
    // methods (ResponseBase<XxxHeaders, Model> / Response<XxxHeaders>) that wrap the protocol
    // *WithResponseInternal methods, so they are RETAINED as the internal typed layer. They are moved
    // out of the public package into implementation so they add no public API, and the hand-written
    // Share* clients delegate to them. The generated ShareClient/ShareAsyncClient names collide with
    // the hand-written public ShareClient/ShareAsyncClient; relocating into implementation resolves it.
    private static final List<String> CONVENIENCE_CLIENTS_TO_RELOCATE = Arrays.asList(
        "ServiceClient", "ServiceAsyncClient",
        "DirectoryClient", "DirectoryAsyncClient",
        "FileClient", "FileAsyncClient",
        "ShareClient", "ShareAsyncClient");

    private static final String IMPL_PACKAGE = "com.azure.storage.file.share.implementation";

    // The generated operation groups that send the service requests.
    private static final List<String> OPERATION_GROUP_CLASSES
        = Arrays.asList("DirectoriesImpl", "FilesImpl", "ServicesImpl", "SharesImpl");

    private static final String MODULE_INFO_PATH = "src/main/java/module-info.java";

    // Directives the hand-written code needs that the generated module-info doesn't declare: the storage-common
    // dependency, the hand-written public packages, and the implementation packages azure-core reflects on.
    private static final List<String> MODULE_INFO_DIRECTIVES = Arrays.asList(
        "requires transitive com.azure.storage.common;",
        "exports com.azure.storage.file.share.options;",
        "exports com.azure.storage.file.share.sas;",
        "exports com.azure.storage.file.share.specialized;",
        "opens com.azure.storage.file.share.implementation to com.azure.core;",
        "opens com.azure.storage.file.share.implementation.util to com.azure.core;");

    private static final List<Class<?>> DIRECTIVE_ORDER
        = Arrays.asList(ModuleRequiresDirective.class, ModuleExportsDirective.class, ModuleOpensDirective.class);

    // An instance field (class-body indentation) declared non-final with a list initializer.
    private static final Pattern INITIALIZED_LIST_FIELD
        = Pattern.compile("(?m)^    private (?!final |static )[^=;(]+ = new ArrayList<>\\(\\);");

    // A request that sends the standard Range header rather than x-ms-range.
    private static final Pattern RANGE_REQUEST_HEADER = Pattern
        .compile("@HeaderParam\\(\\s*\"Range\"\\s*\\)|HttpHeaderName\\s*\\.\\s*RANGE\\b|fromString\\(\\s*\"Range\"\\s*\\)");

    // Generated implementation classes typed to the generated FileServiceVersion enum, which is deleted (above) in
    // favor of the hand-written public ShareServiceVersion. These are retyped to ShareServiceVersion after generation.
    private static final List<String> IMPL_CLASSES_USING_SERVICE_VERSION
        = Arrays.asList("AzureFileStorageImpl", "DirectoriesImpl", "FilesImpl", "ServicesImpl", "SharesImpl");

    @Override
    public void customize(LibraryCustomization customization, Logger logger) {
        removeGeneratedConvenienceClients(customization, logger);

        patchModuleInfo(customization);

        relocateConvenienceClientsToImplementation(customization, logger);

        retypeServiceVersionToShareServiceVersion(customization, logger);

        restoreFluentModels(customization, logger);

        finalizeReadOnlyModelListFields(customization, logger);

        restoreShareFileRangeListNextMarker(customization, logger);

        restoreShareStorageErrorJson(customization, logger);

        writeCorsBeforeProtocolSettings(customization, logger);

        sendRangesInXMsRangeHeader(customization);

        updateImplToMapInternalException(customization.getPackage(IMPL_PACKAGE));
    }

    /**
     * Deletes the generated builders / main service-client surface so the shipped public surface is limited to the
     * hand-written Share*-prefixed clients. The generated {@code implementation/*Impl} operation layer and the
     * relocated convenience clients are retained.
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
     * {@code Internal} suffix, e.g. {@code FileClient} becomes {@code ShareFileClientInternal}.
     * <p>
     * These clients provide the typed {@code WithResponse} methods (for example
     * {@code ResponseBase<FilesGetRangeListHeaders, ShareFileRangeList> getRangeListWithResponse(...)}) that the
     * hand-written {@code Share*} clients delegate to. Moving them:
     * <ul>
     * <li>keeps them out of the public API, because {@code implementation} is not exported;</li>
     * <li>avoids a name clash between the generated and hand-written {@code ShareClient}/{@code ShareAsyncClient}.</li>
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
     * Maps a generated per-resource convenience client name to its internal name: the hand-written {@code Share*}
     * naming with an {@code Internal} suffix. E.g. {@code FileClient} -> {@code ShareFileClientInternal},
     * {@code DirectoryAsyncClient} -> {@code ShareDirectoryAsyncClientInternal}, {@code ShareClient} ->
     * {@code ShareClientInternal}.
     *
     * @param generatedName The generated convenience client name.
     * @return The internal client name.
     */
    private static String internalClientName(String generatedName) {
        String withSharePrefix = generatedName.startsWith("Share") ? generatedName : "Share" + generatedName;
        return withSharePrefix + "Internal";
    }

    /**
     * Sends ranges in the {@code x-ms-range} header, as the shipped client did. The spec uses the standard
     * {@code Range} header, which the service treats the same, but custom pipeline policies, recorded tests and HTTP
     * intermediaries all see the header name. Renaming it where the request is built covers every pipeline, including
     * the ones callers supply. Generation fails if any generated request class still sends {@code Range}, so a new
     * operation group can't silently send the other header.
     *
     * @param customization The library customization.
     */
    private static void sendRangesInXMsRangeHeader(LibraryCustomization customization) {
        PackageCustomization implPackage = customization.getPackage(IMPL_PACKAGE);
        Editor editor = customization.getRawEditor();
        Stream.concat(OPERATION_GROUP_CLASSES.stream(),
            CONVENIENCE_CLIENTS_TO_RELOCATE.stream().map(ShareStorageCustomization::internalClientName))
            // Only reprint the classes that send a range, so the others keep the generator's formatting.
            .filter(className -> {
                String content = editor.getFileContent(PKG_ROOT + "implementation/" + className + ".java");
                return content.contains("@HeaderParam(\"Range\")") || content.contains("HttpHeaderName.RANGE");
            })
            .forEach(className -> implPackage.getClass(className)
                .customizeAst(ast -> ast.getClassByName(className).ifPresent(clazz -> {
                    // @HeaderParam("Range") on the RestProxy service interface methods.
                    clazz.findAll(SingleMemberAnnotationExpr.class,
                        annotation -> "HeaderParam".equals(annotation.getNameAsString())
                            && annotation.getMemberValue().isStringLiteralExpr()
                            && "Range".equals(annotation.getMemberValue().asStringLiteralExpr().getValue()))
                        .forEach(annotation -> annotation.setMemberValue(new StringLiteralExpr("x-ms-range")));
                    // requestOptions.setHeader(HttpHeaderName.RANGE, ...) for optional ranges.
                    clazz.findAll(FieldAccessExpr.class,
                        field -> "RANGE".equals(field.getNameAsString()) && field.getScope().isNameExpr()
                            && "HttpHeaderName".equals(field.getScope().asNameExpr().getNameAsString()))
                        .forEach(field -> field.replace(new MethodCallExpr(new NameExpr("HttpHeaderName"),
                            "fromString", new NodeList<>(new StringLiteralExpr("x-ms-range")))));
                })));

        // Fail generation if any generated class still sends a Range header, for example one the spec adds in a new
        // operation group. Only the classes that build requests are checked: implementation/models legitimately reads
        // and writes an XML element named "Range".
        String implementationRoot = PKG_ROOT + "implementation/";
        List<String> stillSendingRange = editor.getContents()
            .entrySet()
            .stream()
            .filter(file -> file.getKey().startsWith(implementationRoot)
                && file.getKey().indexOf('/', implementationRoot.length()) < 0
                && file.getValue().contains("Code generated by Microsoft")
                && RANGE_REQUEST_HEADER.matcher(file.getValue()).find())
            .map(Map.Entry::getKey)
            .sorted()
            .collect(Collectors.toList());
        if (!stillSendingRange.isEmpty()) {
            throw new IllegalStateException("Generated classes still send a Range header instead of x-ms-range: "
                + stillSendingRange + ". Add them to OPERATION_GROUP_CLASSES or CONVENIENCE_CLIENTS_TO_RELOCATE.");
        }
    }

    /**
     * Retypes the generated {@code implementation/*Impl} classes from the generated {@code FileServiceVersion} enum
     * (deleted by {@link #removeGeneratedConvenienceClients}) to the hand-written public
     * {@code com.azure.storage.file.share.ShareServiceVersion}. Both enums live in {@code com.azure.storage.file.share}
     * and share the same shape ({@code implements ServiceVersion}, {@code getVersion()}, {@code getLatest()}), so
     * replacing the type token is safe; it also aligns the impl constructors with the {@code ShareServiceVersion} the
     * hand-written builders pass.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void retypeServiceVersionToShareServiceVersion(LibraryCustomization customization, Logger logger) {
        PackageCustomization implPackage = customization.getPackage(IMPL_PACKAGE);
        Editor editor = customization.getRawEditor();
        for (String implName : IMPL_CLASSES_USING_SERVICE_VERSION) {
            if (editor.getFileContent(PKG_ROOT + "implementation/" + implName + ".java").contains("FileServiceVersion")) {
                implPackage.getClass(implName)
                    .customizeAst(ast -> renameType(ast, "FileServiceVersion", "ShareServiceVersion"));
                logger.info("Retyped FileServiceVersion -> ShareServiceVersion in {}", implName);
            }
        }
    }

    /**
     * Keeps the {@code nextMarker} property on {@code ShareFileRangeList}, which shipped in GA before the TypeSpec
     * migration but is absent from the spec model. The spec splits range listing into {@code getRangeList}
     * ({@code ShareFileRangeList}, no marker) and the paged {@code listAllRanges} ({@code ShareFileRangeListSegment},
     * which carries {@code NextMarker}); the {@code listAllRanges} / {@code listAllRangesDiff} paged iterables use the
     * latter, as the other languages do. The getter and setter are kept only for backward compatibility and are
     * deprecated. The field is added after the other fields and the getter and setter ahead of {@code toXml}, and the
     * XML round trip is extended to write and read {@code NextMarker}.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void restoreShareFileRangeListNextMarker(LibraryCustomization customization, Logger logger) {
        customization.getClass(MODELS_PACKAGE, "ShareFileRangeList").customizeAst(ast -> ast
            .getClassByName("ShareFileRangeList")
            .ifPresent(clazz -> {
                String deprecation = "Use {@code ShareFileClient.listAllRanges} / {@code listAllRangesDiff} (or the "
                    + "async equivalents), which page through ranges and handle the continuation marker.";

                MethodDeclaration getter = new MethodDeclaration();
                getter.setName("getNextMarker");
                getter.setModifiers(Modifier.Keyword.PUBLIC);
                getter.setType("String");
                getter.setBody(StaticJavaParser.parseBlock("{ return this.nextMarker; }"));
                getter.addMarkerAnnotation("Deprecated");
                getter.setJavadocComment(
                    new Javadoc(JavadocDescription.parseText("Get the nextMarker property: The NextMarker property."))
                        .addBlockTag("return", "the nextMarker value.")
                        .addBlockTag("deprecated", deprecation));

                MethodDeclaration setter = new MethodDeclaration();
                setter.setName("setNextMarker");
                setter.setModifiers(Modifier.Keyword.PUBLIC);
                setter.setType("ShareFileRangeList");
                setter.addParameter("String", "nextMarker");
                setter.setBody(StaticJavaParser.parseBlock("{ this.nextMarker = nextMarker; return this; }"));
                setter.addMarkerAnnotation("Deprecated");
                setter.setJavadocComment(
                    new Javadoc(JavadocDescription.parseText("Set the nextMarker property: The NextMarker property."))
                        .addBlockTag("param", "nextMarker", "the nextMarker value to set.")
                        .addBlockTag("return", "the ShareFileRangeList object itself.")
                        .addBlockTag("deprecated", deprecation));

                NodeList<BodyDeclaration<?>> members = clazz.getMembers();
                int toXmlIndex = members.indexOf(clazz.getMethodsByName("toXml").get(0));
                members.add(toXmlIndex, setter);
                members.add(toXmlIndex, getter);
                List<FieldDeclaration> fields = clazz.getFields();
                members.addAfter(StaticJavaParser.parseBodyDeclaration("private String nextMarker;"),
                    fields.get(fields.size() - 1));

                // Write NextMarker last, ahead of the closing element.
                clazz.getMethodsBySignature("toXml", "XmlWriter", "String").forEach(toXml -> {
                    BlockStmt body = toXml.getBody().get();
                    body.addStatement(body.getStatements().size() - 1, StaticJavaParser
                        .parseStatement("xmlWriter.writeStringElement(\"NextMarker\", this.nextMarker);"));
                });

                // Read NextMarker in a new branch after ClearRange, ahead of the branch skipping unknown elements.
                clazz.getMethodsBySignature("fromXml", "XmlReader", "String")
                    .forEach(fromXml -> fromXml
                        .findFirst(IfStmt.class, branch -> branch.getCondition().toString().contains("\"ClearRange\""))
                        .ifPresent(clearRangeBranch -> clearRangeBranch.setElseStmt(new IfStmt(
                            StaticJavaParser.parseExpression("\"NextMarker\".equals(elementName.getLocalPart())"),
                            StaticJavaParser.parseBlock(
                                "{ deserializedShareFileRangeList.nextMarker = reader.getStringElement(); }"),
                            clearRangeBranch.getElseStmt().map(Statement::clone).orElse(null)))));
                logger.info("Restored ShareFileRangeList.nextMarker");
            }));
    }

    /**
     * Writes {@code Cors} ahead of {@code ProtocolSettings} when serializing {@code ShareServiceProperties}, the order
     * the shipped client sent and the Set File Service Properties REST documentation lists. The spec declares
     * {@code protocol} before {@code cors}, so the generated {@code toXml} would otherwise reorder the request body.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void writeCorsBeforeProtocolSettings(LibraryCustomization customization, Logger logger) {
        customization.getClass(MODELS_PACKAGE, "ShareServiceProperties").customizeAst(ast -> ast
            .getClassByName("ShareServiceProperties")
            .ifPresent(clazz -> clazz.getMethodsBySignature("toXml", "XmlWriter", "String").forEach(toXml -> {
                NodeList<Statement> statements = toXml.getBody().get().getStatements();
                Statement protocolSettings = statements.stream()
                    .filter(statement -> statement.toString().contains("\"ProtocolSettings\""))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("toXml writes no ProtocolSettings"));
                Statement cors = statements.stream()
                    .filter(statement -> statement.isIfStmt() && statement.toString().contains("\"Cors\""))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("toXml writes no Cors"));
                protocolSettings.remove();
                statements.addAfter(protocolSettings, cors);
                logger.info("Moved ProtocolSettings after Cors in ShareServiceProperties.toXml");
            })));
    }

    /**
     * Restores the "fluent" shape of models that shipped as {@code @Fluent} (public no-arg constructor + setters)
     * before the TypeSpec migration. With {@code required-fields-as-ctor-args: true} (which must stay true so new
     * models keep required parameters on their constructor) these regenerate as {@code @Immutable} with a
     * required-args constructor and no setters -- a breaking change. Each named model is converted back purely via the
     * JavaParser AST (no string replacement): {@code @Immutable} becomes {@code @Fluent}, {@code final} is removed from
     * instance fields, a public no-arg constructor is added, a public fluent setter is added for each field, and the
     * generated required-args constructor is made private (it is not part of the shipped API; {@code fromXml}, which
     * is left untouched, still uses it).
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

                        MethodDeclaration setter = new MethodDeclaration();
                        setter.setName(setterName);
                        setter.setModifiers(Modifier.Keyword.PUBLIC);
                        setter.setType(modelName);
                        setter.addParameter(variable.getTypeAsString(), fieldName);
                        setter.setBody(StaticJavaParser.parseBlock(
                            "{ this." + fieldName + " = " + fieldName + "; return this; }"));
                        setter.addMarkerAnnotation("Generated");
                        setter.setJavadocComment(new Javadoc(
                            JavadocDescription.parseText("Set the " + fieldName + " property."))
                            .addBlockTag("param", fieldName, "the " + fieldName + " value to set.")
                            .addBlockTag("return", "the " + modelName + " object itself."));

                        members.add(indexOfGetter(members, fieldName) + 1, setter);
                    });
            });
            logger.info("Restored fluent shape for model: {}", modelName);
        });
    }

    /**
     * Fixes the initialized, non-final list fields the emitter generates for optional unwrapped XML arrays on read-only
     * ({@code @Immutable}) models, so checkstyle's {@code EnforceFinalFieldsCheck} can check them instead of being
     * suppressed for the whole class. A field that {@code fromXml} only adds to is made {@code final}. A field that
     * {@code fromXml} replaces has a dead initializer, which is removed. Runs after {@link #restoreFluentModels}, so
     * models restored to {@code @Fluent} (whose setters replace the list and rely on its default) are left alone.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void finalizeReadOnlyModelListFields(LibraryCustomization customization, Logger logger) {
        Editor editor = customization.getRawEditor();
        for (String modelsPackage : Arrays.asList(MODELS_PACKAGE, IMPL_PACKAGE + ".models")) {
            String directory = "src/main/java/" + modelsPackage.replace('.', '/') + "/";
            List<String> classNames = editor.getContents()
                .keySet()
                .stream()
                .filter(path -> path.startsWith(directory) && path.indexOf('/', directory.length()) < 0
                    && path.endsWith(".java"))
                // Only reprint the classes that need the fix, so the others keep the generator's formatting.
                .filter(path -> {
                    String content = editor.getFileContent(path);
                    return content.contains("@Immutable") && INITIALIZED_LIST_FIELD.matcher(content).find();
                })
                .map(path -> path.substring(directory.length(), path.length() - ".java".length()))
                .sorted()
                .collect(Collectors.toList());

            for (String className : classNames) {
                customization.getClass(modelsPackage, className)
                    .customizeAst(ast -> ast.getClassByName(className)
                        .filter(clazz -> clazz.isAnnotationPresent("Immutable"))
                        .ifPresent(clazz -> clazz.getFields()
                            .stream()
                            .filter(field -> !field.isStatic() && !field.isFinal()
                                && field.getVariable(0).getInitializer().isPresent())
                            .forEach(field -> {
                                VariableDeclarator variable = field.getVariable(0);
                                String name = variable.getNameAsString();
                                boolean replaced = clazz.findAll(AssignExpr.class)
                                    .stream()
                                    .anyMatch(assign -> assign.getTarget().isFieldAccessExpr()
                                        && name.equals(assign.getTarget().asFieldAccessExpr().getNameAsString()));
                                if (replaced) {
                                    variable.removeInitializer();
                                } else {
                                    field.addModifier(Modifier.Keyword.FINAL);
                                }
                                logger.info("{} {}.{}", replaced ? "Removed the dead initializer of" : "Made final",
                                    className, name);
                            })));
            }
        }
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
     * Restores JSON deserialization on the internal {@code ShareStorageError}. The emitter generates a model as either
     * {@code XmlSerializable} or {@code JsonSerializable}, never both, so the XML-only error model would fall back to
     * azure-core's reflective Jackson deserializer for a JSON error body. On the module path Jackson cannot access
     * {@code implementation.models} (it is opened only to {@code com.azure.core}), so the error would surface as a
     * plain {@code HttpResponseException}/{@code RuntimeException} instead of {@code ShareStorageException}. The
     * pre-migration model implemented both interfaces; this restores that, accepting both the bare and the
     * {@code {"error": {...}}}-wrapped forms. Each field is read under its own camel-case name, as the pre-migration
     * model read it, so fields the spec adds are picked up automatically. {@code toJson} writes the same names; it is
     * required by {@code JsonSerializable} but the error model is never serialized to JSON.
     *
     * @param customization The library customization.
     * @param logger The logger.
     */
    private static void restoreShareStorageErrorJson(LibraryCustomization customization, Logger logger) {
        customization.getClass("com.azure.storage.file.share.implementation.models", "ShareStorageError")
            .customizeAst(ast -> ast.getClassByName("ShareStorageError").ifPresent(clazz -> {
                ast.addImport("com.azure.json.JsonReader");
                ast.addImport("com.azure.json.JsonSerializable");
                ast.addImport("com.azure.json.JsonToken");
                ast.addImport("com.azure.json.JsonWriter");
                ast.addImport("java.io.IOException");
                clazz.addImplementedType("JsonSerializable<ShareStorageError>");

                List<VariableDeclarator> fields = clazz.getFields()
                    .stream()
                    .filter(field -> !field.isStatic())
                    .map(field -> field.getVariable(0))
                    .collect(Collectors.toList());

                addToJson(clazz, fields);
                addFromJson(clazz);
                addReadShareStorageError(clazz, fields);
                logger.info("Restored JSON deserialization on ShareStorageError");
            }));
    }

    /**
     * Adds {@code toJson}, which writes each field under its own name.
     *
     * @param clazz The ShareStorageError class.
     * @param fields The instance fields of ShareStorageError.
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
     * node, and reads it with {@code readShareStorageError}.
     *
     * @param clazz The ShareStorageError class.
     */
    private static void addFromJson(ClassOrInterfaceDeclaration clazz) {
        MethodDeclaration fromJson = clazz.addMethod("fromJson", Modifier.Keyword.PUBLIC, Modifier.Keyword.STATIC);
        fromJson.setType("ShareStorageError");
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
            "                return readShareStorageError(bufferedReader);",
            "            }",
            "            bufferedReader.skipChildren();",
            "        }",
            "        return readShareStorageError(bufferedReader.reset());",
            "    });",
            "}")));
        fromJson.setJavadocComment(new Javadoc(
            JavadocDescription.parseText("Reads an instance of ShareStorageError from the JsonReader."))
            .addBlockTag("param", "jsonReader", "The JsonReader being read.")
            .addBlockTag("return", "An instance of ShareStorageError if the JsonReader was pointing to an "
                + "instance of it, or null if it was pointing to JSON null.")
            .addBlockTag("throws", "IOException", "If an error occurs while reading the ShareStorageError."));
    }

    /**
     * Adds {@code readShareStorageError}, which reads each field by name and skips anything else.
     *
     * @param clazz The ShareStorageError class.
     * @param fields The instance fields of ShareStorageError.
     */
    private static void addReadShareStorageError(ClassOrInterfaceDeclaration clazz, List<VariableDeclarator> fields) {
        BlockStmt readObject = StaticJavaParser.parseBlock(String.join("\n",
            "{",
            "    ShareStorageError deserialized = new ShareStorageError();",
            "    while (reader.nextToken() != JsonToken.END_OBJECT) {",
            "        String fieldName = reader.getFieldName();",
            "        reader.nextToken();",
            "    }",
            "    return deserialized;",
            "}"));
        readObject.findFirst(WhileStmt.class).get().getBody().asBlockStmt().addStatement(readFieldStatement(fields));

        MethodDeclaration readShareStorageError = clazz.addMethod("readShareStorageError", Modifier.Keyword.PRIVATE,
            Modifier.Keyword.STATIC);
        readShareStorageError.setType("ShareStorageError");
        readShareStorageError.addParameter("JsonReader", "jsonReader");
        readShareStorageError.addThrownException(StaticJavaParser.parseClassOrInterfaceType("IOException"));
        readShareStorageError.setBody(new BlockStmt().addStatement(new ReturnStmt(new MethodCallExpr(
            new NameExpr("jsonReader"), "readObject",
            new NodeList<>(new LambdaExpr(new Parameter(new UnknownType(), "reader"), readObject))))));
    }

    /**
     * Builds the if/else-if chain that reads the current JSON field into the matching ShareStorageError field, and
     * skips the value of any other field.
     *
     * @param fields The instance fields of ShareStorageError.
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

    // Writes a ShareStorageError field: strings and numbers directly, and expandable string enums by their value.
    private static String jsonWriteStatement(VariableDeclarator field) {
        String name = field.getNameAsString();
        switch (field.getTypeAsString()) {
            case "String":
                return "jsonWriter.writeStringField(\"" + name + "\", this." + name + ");";

            case "Integer":
                return "jsonWriter.writeNumberField(\"" + name + "\", this." + name + ");";

            default:
                return "jsonWriter.writeStringField(\"" + name + "\", this." + name + " == null ? null : this." + name
                    + ".toString());";
        }
    }

    // Reads a ShareStorageError field, the counterpart of jsonWriteStatement.
    private static String jsonReadExpression(VariableDeclarator field) {
        switch (field.getTypeAsString()) {
            case "String":
                return "reader.getString()";

            case "Integer":
                return "reader.getNullable(JsonReader::getInt)";

            default:
                return field.getTypeAsString() + ".fromString(reader.getString())";
        }
    }

    /**
     * Maps the generated {@code ShareStorageErrorException} to the public {@code ShareStorageException} in each
     * implementation class that calls the service. Methods returning {@code Mono} get
     * {@code .onErrorMap(ShareStorageErrorException.class, ModelHelper::mapToShareStorageException)}; the others have
     * their body wrapped in a try-catch that rethrows {@code ModelHelper.mapToShareStorageException(e)}.
     * {@code getServiceVersion()} is skipped, as it only returns a field.
     *
     * @param implPackage The implementation package.
     */
    private static void updateImplToMapInternalException(PackageCustomization implPackage) {
        for (String implToUpdate : OPERATION_GROUP_CLASSES) {
            implPackage.getClass(implToUpdate).customizeAst(ast -> {
                ast.addImport("com.azure.storage.file.share.implementation.util.ModelHelper");
                ast.addImport("com.azure.storage.file.share.implementation.models.ShareStorageErrorException");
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
            .parseExpression("x.onErrorMap(ShareStorageErrorException.class, ModelHelper::mapToShareStorageException)")
            .asMethodCallExpr();
        onErrorMap.setScope(returnStmt.getExpression().get());
        returnStmt.setExpression(onErrorMap);
    }

    private static void addErrorMappingToSyncMethod(MethodDeclaration method) {
        // The whole method body becomes the try block.
        BlockStmt tryBlock = method.getBody().get();
        BlockStmt catchBlock = new BlockStmt(new NodeList<>(StaticJavaParser.parseStatement(
            "throw ModelHelper.mapToShareStorageException(internalException);")));
        Parameter catchParameter = new Parameter().setType("ShareStorageErrorException")
            .setName("internalException");
        CatchClause catchClause = new CatchClause(catchParameter, catchBlock);
        TryStmt tryCatchMap = new TryStmt(tryBlock, new NodeList<>(catchClause), null);

        method.setBody(new BlockStmt(new NodeList<>(tryCatchMap)));
    }
}
