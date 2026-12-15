// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.blob.implementation.util;

import com.azure.core.util.Context;
import com.azure.core.http.rest.StreamResponse;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpRange;
import com.azure.core.http.RequestConditions;
import com.azure.core.http.rest.RequestOptions;
import com.azure.core.http.rest.Response;
import com.azure.core.http.rest.SimpleResponse;
import com.azure.core.util.BinaryData;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.logging.ClientLogger;
import com.azure.core.util.polling.LongRunningOperationStatus;
import com.azure.storage.blob.BlobAsyncClient;
import com.azure.storage.blob.implementation.accesshelpers.BlobDownloadHeadersConstructorProxy;
import com.azure.storage.blob.implementation.accesshelpers.BlobItemConstructorProxy;
import com.azure.storage.blob.implementation.accesshelpers.BlobPropertiesConstructorProxy;
import com.azure.storage.blob.implementation.accesshelpers.BlobQueryHeadersConstructorProxy;
import com.azure.storage.blob.implementation.models.BlobLayoutInternal;
import com.azure.storage.blob.implementation.models.BlobLayoutEndpointsEndpointItem;
import com.azure.storage.blob.implementation.models.BlobLayoutRangesRangeItem;
import com.azure.storage.blob.implementation.models.BlobCopySourceTags;
import com.azure.storage.blob.implementation.models.BlobItemInternal;
import com.azure.storage.blob.implementation.models.BlobName;
import com.azure.storage.blob.implementation.models.BlobPropertiesInternalDownload;
import com.azure.storage.blob.implementation.models.BlobStorageError;
import com.azure.storage.blob.implementation.models.BlobStorageErrorException;
import com.azure.storage.blob.implementation.models.BlobTag;
import com.azure.storage.blob.implementation.models.BlobTags;
import com.azure.storage.blob.implementation.models.BlobsDownloadHeaders;
import com.azure.storage.blob.implementation.models.BlobsQueryHeaders;
import com.azure.storage.blob.implementation.models.FilterBlobItem;
import com.azure.storage.blob.models.BlobBeginCopySourceRequestConditions;
import com.azure.storage.blob.models.BlobContainerListDetails;
import com.azure.storage.blob.models.BlobCopySourceTagsMode;
import com.azure.storage.blob.models.BlobCorsRule;
import com.azure.storage.blob.models.BlobDownloadAsyncResponse;
import com.azure.storage.blob.models.BlobDownloadHeaders;
import com.azure.storage.blob.models.BlobDownloadResponse;
import com.azure.storage.blob.models.BlobErrorCode;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobLeaseRequestConditions;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.BlobQueryHeaders;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.blob.models.BlobRetentionPolicy;
import com.azure.storage.blob.models.BlobSignedIdentifier;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.CopyStatusType;
import com.azure.storage.common.LayoutAwareRouting;
import com.azure.storage.blob.models.ListBlobContainersIncludeType;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.models.ObjectReplicationPolicy;
import com.azure.storage.blob.models.ObjectReplicationRule;
import com.azure.storage.blob.models.ObjectReplicationStatus;
import com.azure.storage.blob.models.PageBlobCopyIncrementalRequestConditions;
import com.azure.storage.blob.models.PageRange;
import com.azure.storage.blob.models.ParallelTransferOptions;
import com.azure.storage.blob.SessionContext.SessionMode;
import com.azure.storage.blob.models.StorageResponseSerializationFormat;
import com.azure.storage.blob.models.TaggedBlobItem;
import com.azure.storage.common.Utility;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.implementation.StorageImplUtils;
import com.azure.xml.XmlReader;
import com.azure.xml.XmlSerializable;
import com.azure.xml.XmlWriter;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.UnsupportedEncodingException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import javax.xml.stream.XMLStreamException;

/**
 * This class provides helper methods for common model patterns.
 * <p>
 * RESERVED FOR INTERNAL USE.
 */
public final class ModelHelper {
    private static final ClientLogger LOGGER = new ClientLogger(ModelHelper.class);

    /**
     * Attaches {@code Accept: application/xml} to the request options of an operation the generated layer left
     * without an Accept header.
     * <p>
     * The shipped SDK sends {@code application/xml} on every operation, including those that return no body. The
     * emitter only declares an Accept where the response has a media type to derive one from, so the rest would go
     * out as the transport default. This is applied to the request options the operation already carries rather than
     * through a pipeline policy, because consumers such as DataLake and Blob Batch build blob clients over their own
     * pipelines and would not pick a blob-builder policy up.
     *
     * @param requestOptions The request options for the operation; may be {@code null}.
     * @return The request options carrying the Accept header.
     */
    public static RequestOptions xmlAccept(RequestOptions requestOptions) {
        RequestOptions options = requestOptions == null ? new RequestOptions() : requestOptions;
        return options.setHeader(HttpHeaderName.ACCEPT, "application/xml");
    }

    /**
     * Indicates the default size above which the upload will be broken into blocks and parallelized.
     */
    public static final long BLOB_DEFAULT_MAX_SINGLE_UPLOAD_SIZE = 256L * Constants.MB;

    private static final HttpHeaderName X_MS_ERROR_CODE = HttpHeaderName.fromString("x-ms-error-code");

    /**
     * Indicates the number of bytes in a page.
     */
    public static final int PAGE_BYTES = 512;

    /**
     * The format that {@link StorageResponseSerializationFormat#AUTO} currently resolves to on the
     * wire. Changing this constant is a behavioral change (and should be noted in the CHANGELOG)
     * but it is not a public API change.
     */
    private static final StorageResponseSerializationFormat DEFAULT_SERIALIZATION_FORMAT
        = StorageResponseSerializationFormat.ARROW;

    // Change this value to switch AUTO session authentication behavior across all clients and policies.
    private static final SessionMode DEFAULT_SESSION_MODE = SessionMode.DISABLED;

    /**
     * The routing mode that {@link LayoutAwareRouting#AUTO} currently resolves to. Changing this constant
     * is a behavioral change, but it is not a public API change.
     */
    private static final LayoutAwareRouting DEFAULT_LAYOUT_AWARE_ROUTING = LayoutAwareRouting.DISABLED;

    static final String UNSUPPORTED_DATA_LOCALITY_WARNING
        = "Layout-aware routing was enabled, but this client does not support data locality. "
            + "The download will use the configured endpoint.";

    /**
     * Determines whether the passed authority is IP style, that is, it is of the format {@code <host>:<port>}.
     *
     * @param authority The authority of a URL.
     * @throws MalformedURLException If the authority is malformed.
     * @return Whether the authority is IP style.
     */
    public static boolean determineAuthorityIsIpStyle(String authority) throws MalformedURLException {
        return new URL("http://" + authority).getPort() != -1;
    }

    /**
     * Fills in default values for a ParallelTransferOptions where no value has been set. This will construct a new
     * object for safety.
     *
     * @param other The options to fill in defaults.
     * @return An object with defaults filled in for null values in the original.
     */
    public static ParallelTransferOptions populateAndApplyDefaults(ParallelTransferOptions other) {
        other = other == null ? new ParallelTransferOptions() : other;

        Long blockSize = other.getBlockSizeLong();
        if (blockSize == null) {
            blockSize = (long) BlobAsyncClient.BLOB_DEFAULT_UPLOAD_BLOCK_SIZE;
        }

        Integer maxConcurrency = other.getMaxConcurrency();
        if (maxConcurrency == null) {
            maxConcurrency = BlobAsyncClient.BLOB_DEFAULT_NUMBER_OF_BUFFERS;
        }

        Long maxSingleUploadSize = other.getMaxSingleUploadSizeLong();
        if (maxSingleUploadSize == null) {
            maxSingleUploadSize = BLOB_DEFAULT_MAX_SINGLE_UPLOAD_SIZE;
        }

        return new ParallelTransferOptions().setBlockSizeLong(blockSize)
            .setMaxConcurrency(maxConcurrency)
            .setProgressListener(other.getProgressListener())
            .setMaxSingleUploadSizeLong(maxSingleUploadSize);
    }

    /**
     * Fills in default values for a ParallelTransferOptions where no value has been set. This will construct a new
     * object for safety.
     *
     * @param other The options to fill in defaults.
     * @return An object with defaults filled in for null values in the original.
     */
    public static com.azure.storage.common.ParallelTransferOptions
        populateAndApplyDefaults(com.azure.storage.common.ParallelTransferOptions other) {
        other = other == null ? new com.azure.storage.common.ParallelTransferOptions() : other;

        Long blockSize = other.getBlockSizeLong();
        if (blockSize == null) {
            blockSize = (long) BlobAsyncClient.BLOB_DEFAULT_UPLOAD_BLOCK_SIZE;
        }

        Integer maxConcurrency = other.getMaxConcurrency();
        if (maxConcurrency == null) {
            maxConcurrency = BlobAsyncClient.BLOB_DEFAULT_NUMBER_OF_BUFFERS;
        }

        Long maxSingleUploadSize = other.getMaxSingleUploadSizeLong();
        if (maxSingleUploadSize == null) {
            maxSingleUploadSize = BLOB_DEFAULT_MAX_SINGLE_UPLOAD_SIZE;
        }

        return new com.azure.storage.common.ParallelTransferOptions().setBlockSizeLong(blockSize)
            .setMaxConcurrency(maxConcurrency)
            .setProgressListener(other.getProgressListener())
            .setMaxSingleUploadSizeLong(maxSingleUploadSize);
    }

    /**
     * Transforms a blob type into a common type.
     * @param blobOptions {@link ParallelTransferOptions}
     * @return {@link com.azure.storage.common.ParallelTransferOptions}
     */
    public static com.azure.storage.common.ParallelTransferOptions
        wrapBlobOptions(ParallelTransferOptions blobOptions) {
        return new com.azure.storage.common.ParallelTransferOptions().setBlockSizeLong(blobOptions.getBlockSizeLong())
            .setMaxConcurrency(blobOptions.getMaxConcurrency())
            .setProgressListener(blobOptions.getProgressListener())
            .setMaxSingleUploadSizeLong(blobOptions.getMaxSingleUploadSizeLong());
    }

    /**
     * Transforms {@link BlobsDownloadHeaders} into a public {@link BlobDownloadHeaders}. The error code and content
     * type are read from the raw response headers, as the generated header class doesn't carry them.
     *
     * @param internalHeaders {@link BlobsDownloadHeaders}
     * @param rawHeaders The raw response headers.
     * @return {@link BlobDownloadHeaders}
     */
    public static BlobDownloadHeaders populateBlobDownloadHeaders(BlobsDownloadHeaders internalHeaders,
        HttpHeaders rawHeaders) {
        /*
        We have these two types because we needed to update this interface in a way that could not be generated
        (getObjectReplicationSourcePolicies), so we switched to generating BlobDownloadHeaders into implementation and
        wrapping it. Because it's headers type, we couldn't change the name of the generated type.
         */
        return BlobDownloadHeadersConstructorProxy.create(internalHeaders)
            .setErrorCode(getErrorCode(rawHeaders))
            .setContentType(getHeaderValue(rawHeaders, HttpHeaderName.CONTENT_TYPE));
    }

    /**
     * Gets whether layout-aware routing should be used after resolving the default routing mode and checking pipeline
     * support. If routing was explicitly enabled for an unsupported pipeline, logs a warning and returns {@code false}.
     *
     * @param layoutAwareRouting The layout-aware routing option.
     * @param pipeline The pipeline used by the client.
     * @return Whether layout-aware routing should be used.
     */
    public static boolean isLayoutRoutingEnabled(LayoutAwareRouting layoutAwareRouting, HttpPipeline pipeline) {
        return isLayoutRoutingEnabled(layoutAwareRouting, pipeline, LOGGER);
    }

    static boolean isLayoutRoutingEnabled(LayoutAwareRouting layoutAwareRouting, HttpPipeline pipeline,
        ClientLogger logger) {
        if (resolveLayoutAwareRouting(layoutAwareRouting) != LayoutAwareRouting.ENABLED) {
            return false;
        }
        if (StorageImplUtils.pipelineSupportsDataLocality(pipeline)) {
            return true;
        }
        if (layoutAwareRouting == LayoutAwareRouting.ENABLED) {
            logger.warning(UNSUPPORTED_DATA_LOCALITY_WARNING);
        }
        return false;
    }

    /**
     * Resolves a user-supplied {@link LayoutAwareRouting} to a concrete routing mode.
     * Treats {@code null} and {@link LayoutAwareRouting#AUTO} identically:
     * both yield {@link #DEFAULT_LAYOUT_AWARE_ROUTING}.
     *
     * @param layoutAwareRouting The routing mode requested by the caller, or {@code null} if unset.
     * @return The concrete routing mode to use.
     */
    public static LayoutAwareRouting resolveLayoutAwareRouting(LayoutAwareRouting layoutAwareRouting) {
        if (layoutAwareRouting == null || layoutAwareRouting == LayoutAwareRouting.AUTO) {
            return DEFAULT_LAYOUT_AWARE_ROUTING;
        }
        return layoutAwareRouting;
    }

    /**
     * Copies layout options and pins continuation requests to the initial response ETag.
     *
     * @param options The layout options.
     * @param marker The continuation marker.
     * @param layoutETag The ETag from the first page observed by this enumeration.
     * @return The options to use for the request.
     */
    public static BlobGetLayoutOptions getLayoutOptionsWithLockedETag(BlobGetLayoutOptions options, String marker,
        String layoutETag) {
        if (marker == null || layoutETag == null) {
            return options;
        }

        BlobGetLayoutOptions finalOptions = options == null ? new BlobGetLayoutOptions() : options;
        return new BlobGetLayoutOptions().setRange(finalOptions.getRange())
            .setRequestConditions(
                copyBlobRequestConditionsWithIfMatch(finalOptions.getRequestConditions(), layoutETag));
    }

    /**
     * Copies request conditions and replaces If-Match when an ETag is provided.
     *
     * @param source The request conditions to copy.
     * @param layoutETag The ETag to use for If-Match.
     * @return The copied request conditions.
     */
    public static BlobRequestConditions copyBlobRequestConditionsWithIfMatch(BlobRequestConditions source,
        String layoutETag) {
        // ScrubEtagPolicy strips the quotes from the response ETag, but RFC 9110 requires them on the wire.
        if (source == null) {
            return new BlobRequestConditions().setIfMatch(StorageImplUtils.toETagHeaderValue(layoutETag));
        }

        return copyBlobRequestConditions(source)
            .setIfMatch(layoutETag == null ? source.getIfMatch() : StorageImplUtils.toETagHeaderValue(layoutETag));
    }

    /**
     * Determines whether a layout-fetch failure must fail the download.
     *
     * @param statusCode The layout response status code.
     * @return Whether the failure is fatal.
     */
    public static boolean isFatalLayoutFetchStatus(int statusCode) {
        // The blob cannot be read consistently after these responses.
        return statusCode == 403 || statusCode == 404 || statusCode == 409 || statusCode == 412;
    }

    /**
     * Determines whether an optional layout fetch can fall back to the original blob endpoint.
     *
     * @param exception The layout-fetch failure.
     * @return Whether the failure is a non-fatal service response or a transport failure.
     */
    public static boolean isRecoverableLayoutFetchError(Throwable exception) {
        // Match RequestRetryPolicy's transport-failure classification, including wrapped causes.
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof Error) {
                return false;
            }
            if (cause instanceof BlobStorageException) {
                return !isFatalLayoutFetchStatus(((BlobStorageException) cause).getStatusCode());
            }
            if (cause instanceof IOException || cause instanceof TimeoutException) {
                return true;
            }
        }
        return false;
    }

    /**
     * Determines whether a failure is a 409 Conflict that the service answered with the given error code.
     *
     * <p>The status code alone does not say why the service refused a request: it also answers 409 for reasons such as
     * ContainerBeingDeleted or InvalidBlobType. Methods that treat a conflict as "already exists" use this so that
     * other conflicts still fail.</p>
     *
     * @param throwable The failure.
     * @param errorCode The error code of the conflict to match.
     * @return Whether the failure is a {@link BlobStorageException} with status code 409 and the given error code.
     */
    public static boolean isConflictWithErrorCode(Throwable throwable, BlobErrorCode errorCode) {
        return throwable instanceof BlobStorageException
            && ((BlobStorageException) throwable).getStatusCode() == 409
            && errorCode.equals(((BlobStorageException) throwable).getErrorCode());
    }

    /**
     * Creates the cached value used to fall back to the original blob endpoint after a non-fatal layout failure.
     *
     * @param exception The layout-fetch failure.
     * @return A cache value with no usable layout.
     */
    public static BlobLayoutCacheValue createLayoutFallbackValue(Throwable exception) {
        LOGGER.verbose("Failed to retrieve blob layout for data locality; using the original endpoint.", exception);
        return new BlobLayoutCacheValue(null);
    }

    private static BlobRequestConditions copyBlobRequestConditions(BlobRequestConditions source) {
        if (source == null) {
            return null;
        }

        return new BlobRequestConditions().setLeaseId(source.getLeaseId())
            .setTagsConditions(source.getTagsConditions())
            .setIfModifiedSince(source.getIfModifiedSince())
            .setIfUnmodifiedSince(source.getIfUnmodifiedSince())
            .setIfMatch(source.getIfMatch())
            .setIfNoneMatch(source.getIfNoneMatch())
            .setAccessTierIfModifiedSince(source.getAccessTierIfModifiedSince())
            .setAccessTierIfUnmodifiedSince(source.getAccessTierIfUnmodifiedSince());
    }

    /**
     * Transforms {@link BlobItemInternal} into a public {@link BlobItem}.
     *
     * @param blobItemInternal {@link BlobItemInternal}
     * @return {@link BlobItem}
     */
    public static BlobItem populateBlobItem(BlobItemInternal blobItemInternal) {
        return BlobItemConstructorProxy.create(blobItemInternal);
    }

    public static String toBlobNameString(BlobName blobName) {
        return blobName.isEncoded() != null && blobName.isEncoded()
            ? Utility.urlDecode(blobName.getContent())
            : blobName.getContent();
    }

    public static TaggedBlobItem populateTaggedBlobItem(FilterBlobItem filterBlobItem) {
        return new TaggedBlobItem(filterBlobItem.getContainerName(), filterBlobItem.getName(),
            tagMapFromBlobTags(filterBlobItem.getTags()));
    }

    public static Map<String, String> tagMapFromBlobTags(BlobTags blobTags) {
        if (blobTags == null || CoreUtils.isNullOrEmpty(blobTags.getBlobTagSet())) {
            return Collections.emptyMap();
        } else {
            Map<String, String> tags = new HashMap<>((int) (blobTags.getBlobTagSet().size() / 0.75F));
            for (BlobTag tag : blobTags.getBlobTagSet()) {
                tags.put(tag.getKey(), tag.getValue());
            }
            return tags;
        }
    }

    public static BlobTags toBlobTags(Map<String, String> tags) {
        if (tags == null) {
            return null;
        }

        if (tags.isEmpty()) {
            return new BlobTags(new ArrayList<>());
        }

        List<BlobTag> blobTagSet = new ArrayList<>(tags.size());
        tags.forEach((key, value) -> blobTagSet.add(new BlobTag(key, value)));

        return new BlobTags(blobTagSet);
    }

    public static List<ObjectReplicationPolicy>
        transformObjectReplicationMetadata(Map<String, String> objectReplicationMetadata) {
        if (CoreUtils.isNullOrEmpty(objectReplicationMetadata)) {
            return null;
        }

        Map<String, List<ObjectReplicationRule>> internalSourcePolicies = new HashMap<>();
        for (Map.Entry<String, String> entry : objectReplicationMetadata.entrySet()) {
            String orString = entry.getKey();
            int startIndex = orString.startsWith("or-") ? 3 : 0;
            int index = orString.indexOf('_', startIndex);
            String policyId = orString.substring(startIndex, index);
            String ruleId = orString.substring(index + 1);
            ObjectReplicationRule rule
                = new ObjectReplicationRule(ruleId, ObjectReplicationStatus.fromString(entry.getValue()));
            if (!internalSourcePolicies.containsKey(policyId)) {
                internalSourcePolicies.put(policyId, new ArrayList<>());
            }
            internalSourcePolicies.get(policyId).add(rule);
        }

        List<ObjectReplicationPolicy> objectReplicationSourcePolicies = new ArrayList<>(internalSourcePolicies.size());
        for (Map.Entry<String, List<ObjectReplicationRule>> entry : internalSourcePolicies.entrySet()) {
            objectReplicationSourcePolicies.add(new ObjectReplicationPolicy(entry.getKey(), entry.getValue()));
        }
        return objectReplicationSourcePolicies;
    }

    public static Map<String, String> toObjectReplicationMetadata(List<ObjectReplicationPolicy> policies) {
        if (policies == null) {
            return null;
        }

        if (policies.isEmpty()) {
            return new HashMap<>();
        }

        Map<String, String> objectReplicationMetadata = new HashMap<>((int) (policies.size() / 0.75F));
        policies.forEach(policy -> {
            for (ObjectReplicationRule rule : policy.getRules()) {
                String key = "or-" + policy.getPolicyId() + "_" + rule.getRuleId();
                objectReplicationMetadata.put(key, rule.getStatus().toString());
            }
        });

        return objectReplicationMetadata;
    }

    /**
     * Transforms {@link RequestConditions} into a {@link BlobLeaseRequestConditions}.
     *
     * @param requestConditions {@link RequestConditions}
     * @return {@link BlobLeaseRequestConditions}
     */
    public static BlobLeaseRequestConditions populateBlobLeaseRequestConditions(RequestConditions requestConditions) {
        if (requestConditions == null) {
            return null;
        }

        return new BlobLeaseRequestConditions().setIfMatch(requestConditions.getIfMatch())
            .setIfNoneMatch(requestConditions.getIfNoneMatch())
            .setIfModifiedSince(requestConditions.getIfModifiedSince())
            .setIfUnmodifiedSince(requestConditions.getIfUnmodifiedSince())
            .setTagsConditions(null);
    }

    /**
     * Transforms {@link RequestConditions} into a {@link BlobBeginCopySourceRequestConditions}.
     *
     * @param requestConditions {@link RequestConditions}
     * @return {@link BlobBeginCopySourceRequestConditions}
     */
    public static BlobBeginCopySourceRequestConditions
        populateBlobSourceRequestConditions(RequestConditions requestConditions) {
        if (requestConditions == null) {
            return null;
        }

        return new BlobBeginCopySourceRequestConditions().setIfMatch(requestConditions.getIfMatch())
            .setIfNoneMatch(requestConditions.getIfNoneMatch())
            .setIfModifiedSince(requestConditions.getIfModifiedSince())
            .setIfUnmodifiedSince(requestConditions.getIfUnmodifiedSince())
            .setTagsConditions(null);
    }

    /**
     * Transforms {@link RequestConditions} into a {@link PageBlobCopyIncrementalRequestConditions}.
     *
     * @param requestConditions {@link RequestConditions}
     * @return {@link PageBlobCopyIncrementalRequestConditions}
     */
    public static PageBlobCopyIncrementalRequestConditions
        populateBlobDestinationRequestConditions(RequestConditions requestConditions) {
        if (requestConditions == null) {
            return null;
        }

        return new PageBlobCopyIncrementalRequestConditions().setIfMatch(requestConditions.getIfMatch())
            .setIfNoneMatch(requestConditions.getIfNoneMatch())
            .setIfModifiedSince(requestConditions.getIfModifiedSince())
            .setIfUnmodifiedSince(requestConditions.getIfUnmodifiedSince())
            .setTagsConditions(null);
    }

    public static String getObjectReplicationDestinationPolicyId(Map<String, String> objectReplicationStatus) {
        if (CoreUtils.isNullOrEmpty(objectReplicationStatus)) {
            return null;
        }

        return objectReplicationStatus.get("policy-id");
    }

    public static List<ObjectReplicationPolicy>
        getObjectReplicationSourcePolicies(Map<String, String> objectReplicationStatus) {
        if (CoreUtils.isNullOrEmpty(objectReplicationStatus)) {
            return new ArrayList<>();
        }

        Map<String, List<ObjectReplicationRule>> internalSourcePolicies = new HashMap<>();
        if (getObjectReplicationDestinationPolicyId(objectReplicationStatus) == null) {
            for (Map.Entry<String, String> entry : objectReplicationStatus.entrySet()) {
                String key = entry.getKey();
                int index = key.indexOf('_');
                String policyId = key.substring(0, index);
                String ruleId = key.substring(index + 1);
                ObjectReplicationRule rule
                    = new ObjectReplicationRule(ruleId, ObjectReplicationStatus.fromString(entry.getValue()));
                if (!internalSourcePolicies.containsKey(policyId)) {
                    internalSourcePolicies.put(policyId, new ArrayList<>());
                }
                internalSourcePolicies.get(policyId).add(rule);
            }
        }
        List<ObjectReplicationPolicy> objectReplicationSourcePolicies = new ArrayList<>(internalSourcePolicies.size());
        for (Map.Entry<String, List<ObjectReplicationRule>> entry : internalSourcePolicies.entrySet()) {
            objectReplicationSourcePolicies.add(new ObjectReplicationPolicy(entry.getKey(), entry.getValue()));
        }
        return objectReplicationSourcePolicies;
    }

    public static String getErrorCode(HttpHeaders headers) {
        return getHeaderValue(headers, X_MS_ERROR_CODE);
    }

    /**
     * Reads x-ms-request-server-encrypted from the raw response headers, for operations whose generated response
     * headers don't model it (for example Clear Pages).
     *
     * @param headers The raw response headers.
     * @return Whether the request contents were encrypted, or null if the header is absent.
     */
    public static Boolean isServerEncrypted(HttpHeaders headers) {
        String value = getHeaderValue(headers, HttpHeaderName.fromString("x-ms-request-server-encrypted"));
        return value == null ? null : Boolean.parseBoolean(value);
    }

    /**
     * Reads x-ms-encryption-key-sha256 from the raw response headers, for operations whose generated response
     * headers don't model it (for example Clear Pages).
     *
     * @param headers The raw response headers.
     * @return The SHA-256 hash of the customer-provided encryption key, or null if the header is absent.
     */
    public static String getEncryptionKeySha256(HttpHeaders headers) {
        return getHeaderValue(headers, HttpHeaderName.fromString("x-ms-encryption-key-sha256"));
    }

    // azure-core context key (HttpUtils.AZURE_STREAM_RESPONSE_BODY) that opts a call in to streaming its BinaryData
    // response body instead of buffering it.
    private static final String STREAM_RESPONSE_BODY = "azure-stream-response-body";

    /**
     * Adds the azure-core streaming opt-in to a context, so the generated layer returns the response body as a stream
     * rather than buffering it. Downloads and queries need this: an error part-way through then surfaces while reading,
     * where the retriable download can resume, and large blobs aren't held in memory.
     *
     * @param context The context of the call; may be null.
     * @return The context with streaming enabled.
     */
    public static Context streamingContext(Context context) {
        return (context == null ? Context.NONE : context).addData(STREAM_RESPONSE_BODY, true);
    }

    /**
     * Adapts a streamed generated response to the {@link StreamResponse} the download and query responses are built
     * on. The body must have been requested with {@link #streamingContext(Context)} so it's read lazily.
     *
     * @param response The generated response with a streamed body.
     * @return The equivalent {@link StreamResponse}.
     */
    @SuppressWarnings("deprecation") // StreamResponse(HttpResponse) needs the raw response, which RestProxy doesn't expose.
    public static StreamResponse toStreamResponse(Response<BinaryData> response) {
        return new StreamResponse(response.getRequest(), response.getStatusCode(), response.getHeaders(),
            response.getValue().toFluxByteBuffer());
    }

    public static String getETag(HttpHeaders headers) {
        return getHeaderValue(headers, HttpHeaderName.ETAG);
    }

    private static String getHeaderValue(HttpHeaders headers, HttpHeaderName headerName) {
        if (headers == null) {
            return null;
        }
        return headers.getValue(headerName);
    }

    public static BlobsDownloadHeaders transformBlobDownloadHeaders(HttpHeaders headers) {
        return new BlobsDownloadHeaders(headers);
    }

    /**
     * Transforms the generated layout response body into public blob layout range models.
     *
     * @param layout The generated layout response body.
     * @return The public blob layout ranges.
     */
    public static List<BlobLayoutRange> transformBlobLayoutRanges(BlobLayoutInternal layout) {
        List<BlobLayoutRange> layoutRanges = new ArrayList<>();
        if (layout == null || layout.getRanges() == null || layout.getRanges().getRange() == null) {
            return layoutRanges;
        }

        Map<Integer, URI> endpointsByIndex = new HashMap<>();
        if (layout.getEndpoints() != null && layout.getEndpoints().getEndpoint() != null) {
            for (BlobLayoutEndpointsEndpointItem endpointItem : layout.getEndpoints().getEndpoint()) {
                if (endpointItem != null) {
                    endpointsByIndex.put(endpointItem.getIndex(), toEndpointUri(endpointItem.getValue()));
                }
            }
        }

        for (BlobLayoutRangesRangeItem rangeItem : layout.getRanges().getRange()) {
            if (rangeItem != null) {
                HttpRange httpRange
                    = new HttpRange(rangeItem.getStart(), rangeItem.getEnd() - rangeItem.getStart() + 1);
                layoutRanges.add(new BlobLayoutRange(httpRange, endpointsByIndex.get(rangeItem.getEndpointIndex())));
            }
        }

        return layoutRanges;
    }

    private static URI toEndpointUri(String endpoint) {
        if (CoreUtils.isNullOrEmpty(endpoint)) {
            return null;
        }

        try {
            URI endpointUri = new URI(endpoint);
            if (endpointUri.getHost() != null) {
                return endpointUri;
            }

            endpointUri = new URI("//" + endpoint);
            return endpointUri.getHost() == null ? null : endpointUri;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    public static BlobQueryHeaders transformQueryHeaders(BlobsQueryHeaders headers, HttpHeaders rawHeaders) {
        return BlobQueryHeadersConstructorProxy.create(headers)
            .setErrorCode(getErrorCode(rawHeaders))
            .setContentType(getHeaderValue(rawHeaders, HttpHeaderName.CONTENT_TYPE));
    }

    public static void validateConditionsNotPresent(BlobRequestConditions requestConditions,
        EnumSet<BlobRequestConditionProperty> invalidConditions, String operationName, String parameterName) {
        if (requestConditions == null) {
            return;
        }
        List<String> invalidConditionsFound = null;

        for (BlobRequestConditionProperty condition : invalidConditions) {
            switch (condition) {
                case LEASE_ID:
                    if (requestConditions.getLeaseId() != null) {
                        invalidConditionsFound
                            = invalidConditionsFound == null ? new ArrayList<>() : invalidConditionsFound;
                        invalidConditionsFound.add(BlobRequestConditionProperty.LEASE_ID.toString());
                    }
                    break;

                case TAGS_CONDITIONS:
                    if (requestConditions.getTagsConditions() != null) {
                        invalidConditionsFound
                            = invalidConditionsFound == null ? new ArrayList<>() : invalidConditionsFound;
                        invalidConditionsFound.add(BlobRequestConditionProperty.TAGS_CONDITIONS.toString());
                    }
                    break;

                case IF_MODIFIED_SINCE:
                    if (requestConditions.getIfModifiedSince() != null) {
                        invalidConditionsFound
                            = invalidConditionsFound == null ? new ArrayList<>() : invalidConditionsFound;
                        invalidConditionsFound.add(BlobRequestConditionProperty.IF_MODIFIED_SINCE.toString());
                    }
                    break;

                case IF_UNMODIFIED_SINCE:
                    if (requestConditions.getIfUnmodifiedSince() != null) {
                        invalidConditionsFound
                            = invalidConditionsFound == null ? new ArrayList<>() : invalidConditionsFound;
                        invalidConditionsFound.add(BlobRequestConditionProperty.IF_UNMODIFIED_SINCE.toString());
                    }
                    break;

                case IF_MATCH:
                    if (requestConditions.getIfMatch() != null) {
                        invalidConditionsFound
                            = invalidConditionsFound == null ? new ArrayList<>() : invalidConditionsFound;
                        invalidConditionsFound.add(BlobRequestConditionProperty.IF_MATCH.toString());
                    }
                    break;

                case IF_NONE_MATCH:
                    if (requestConditions.getIfNoneMatch() != null) {
                        invalidConditionsFound
                            = invalidConditionsFound == null ? new ArrayList<>() : invalidConditionsFound;
                        invalidConditionsFound.add(BlobRequestConditionProperty.IF_NONE_MATCH.toString());
                    }
                    break;

                default:
                    break;
            }
        }
        if (invalidConditionsFound != null && !invalidConditionsFound.isEmpty()) {
            String unsupported = String.join(", ", invalidConditionsFound);
            throw LOGGER.logExceptionAsError(new IllegalArgumentException(
                String.format("%s does not support the %s request condition(s) for parameter '%s'.", operationName,
                    unsupported, parameterName)));
        }
    }

    public static Response<BlobProperties> buildBlobPropertiesResponse(BlobDownloadAsyncResponse response) {
        return new SimpleResponse<>(response.getRequest(), response.getStatusCode(), response.getHeaders(),
            BlobPropertiesConstructorProxy
                .create(new BlobPropertiesInternalDownload(response.getDeserializedHeaders())));
    }

    public static Response<BlobProperties> buildBlobPropertiesResponse(BlobDownloadResponse response) {
        return new SimpleResponse<>(response.getRequest(), response.getStatusCode(), response.getHeaders(),
            BlobPropertiesConstructorProxy
                .create(new BlobPropertiesInternalDownload(response.getDeserializedHeaders())));
    }

    public static long getBlobLength(BlobDownloadHeaders headers) {
        return headers.getContentRange() == null
            ? headers.getContentLength()
            : ChunkedDownloadUtils.extractTotalBlobLength(headers.getContentRange());
    }

    /**
     * Gets the MD5 of the whole blob from download headers. A ranged response's Content-MD5 is absent, or covers only
     * the range when range MD5 is requested, so the blob's MD5 comes from x-ms-blob-content-md5 instead.
     *
     * @param headers The download headers.
     * @return The MD5 of the whole blob, or null if the blob has none.
     */
    public static byte[] getBlobContentMd5(BlobDownloadHeaders headers) {
        return headers.getContentRange() == null ? headers.getContentMd5() : headers.getBlobContentMD5();
    }

    public static String tagsToString(Map<String, String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        boolean first = true;  // Flag to track if it's the first element in the loop
        for (Map.Entry<String, String> entry : tags.entrySet()) {
            try {
                if (!first) {
                    sb.append("&");  // Append the delimiter before the key-value pair, except for the first
                } else {
                    first = false;  // Update flag after processing the first entry
                }
                sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8.toString()));
                sb.append("=");
                sb.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8.toString()));
            } catch (UnsupportedEncodingException e) {
                throw LOGGER.logExceptionAsError(new IllegalStateException(e));
            }
        }
        return sb.toString();
    }

    public static LongRunningOperationStatus mapStatusToLongRunningOperationStatus(CopyStatusType status) {
        LongRunningOperationStatus operationStatus;
        switch (status) {
            case SUCCESS:
                operationStatus = LongRunningOperationStatus.SUCCESSFULLY_COMPLETED;
                break;

            case FAILED:
                operationStatus = LongRunningOperationStatus.FAILED;
                break;

            case ABORTED:
                operationStatus = LongRunningOperationStatus.USER_CANCELLED;
                break;

            case PENDING:
                operationStatus = LongRunningOperationStatus.IN_PROGRESS;
                break;

            default:
                throw LOGGER.logExceptionAsError(
                    new IllegalArgumentException("CopyStatusType is not supported. Status: " + status));
        }
        return operationStatus;
    }

    public static boolean validateNoETag(BlobRequestConditions modifiedRequestConditions) {
        if (modifiedRequestConditions == null) {
            return true;
        }
        return modifiedRequestConditions.getIfMatch() == null && modifiedRequestConditions.getIfNoneMatch() == null;
    }

    /**
     * Converts {@link BlobContainerListDetails} into list of {@link ListBlobContainersIncludeType}
     * that contains only options selected. If no option is selected then null is returned.
     *
     * @return a list of selected options converted into {@link ListBlobContainersIncludeType}, null if none
     * of options has been selected.
     */
    public static List<ListBlobContainersIncludeType>
        toIncludeTypes(BlobContainerListDetails blobContainerListDetails) {
        boolean hasDetails = blobContainerListDetails != null
            && (blobContainerListDetails.getRetrieveMetadata()
                || blobContainerListDetails.getRetrieveDeleted()
                || blobContainerListDetails.getRetrieveSystemContainers());
        if (hasDetails) {
            List<ListBlobContainersIncludeType> flags = new ArrayList<>(3);
            if (blobContainerListDetails.getRetrieveDeleted()) {
                flags.add(ListBlobContainersIncludeType.DELETED);
            }
            if (blobContainerListDetails.getRetrieveMetadata()) {
                flags.add(ListBlobContainersIncludeType.METADATA);
            }
            if (blobContainerListDetails.getRetrieveSystemContainers()) {
                flags.add(ListBlobContainersIncludeType.SYSTEM);
            }
            return flags;
        } else {
            return null;
        }
    }

    /**
     * Validates a {@link BlobRetentionPolicy} according to service specs for set properties.
     * @param retentionPolicy {@link BlobRetentionPolicy}
     * @param policyName The name of the variable for errors.
     */
    public static void validateRetentionPolicy(BlobRetentionPolicy retentionPolicy, String policyName) {
        if (retentionPolicy == null) {
            return;
        }
        if (retentionPolicy.isEnabled()) {
            StorageImplUtils.assertInBounds(policyName, retentionPolicy.getDays(), 1, 365);
        }
    }

    /**
     * Sets any null fields to "" since the service requires all Cors rules to be set if some are set.
     * @param originalRule {@link BlobCorsRule}
     * @return The validated {@link BlobCorsRule}
     */
    public static BlobCorsRule validatedCorsRule(BlobCorsRule originalRule) {
        if (originalRule == null) {
            return null;
        }
        BlobCorsRule validRule = new BlobCorsRule();
        validRule.setAllowedHeaders(StorageImplUtils.emptyIfNull(originalRule.getAllowedHeaders()));
        validRule.setAllowedMethods(StorageImplUtils.emptyIfNull(originalRule.getAllowedMethods()));
        validRule.setAllowedOrigins(StorageImplUtils.emptyIfNull(originalRule.getAllowedOrigins()));
        validRule.setExposedHeaders(StorageImplUtils.emptyIfNull(originalRule.getExposedHeaders()));
        validRule.setMaxAgeInSeconds(originalRule.getMaxAgeInSeconds());
        return validRule;
    }

    public static String pageRangeToString(PageRange pageRange) {
        if (pageRange.getStart() < 0 || pageRange.getEnd() <= 0) {
            throw new IllegalArgumentException(
                "PageRange's start and end values must be greater than or equal to " + "0 if specified.");
        }
        if (pageRange.getStart() % PAGE_BYTES != 0) {
            throw new IllegalArgumentException("PageRange's start value must be a multiple of 512.");
        }
        if (pageRange.getEnd() % PAGE_BYTES != PAGE_BYTES - 1) {
            throw new IllegalArgumentException("PageRange's end value must be 1 less than a multiple of 512.");
        }
        if (pageRange.getEnd() <= pageRange.getStart()) {
            throw new IllegalArgumentException("PageRange's End value must be after the start.");
        }
        return "bytes=" + pageRange.getStart() + '-' + pageRange.getEnd();
    }

    public static List<BlobSignedIdentifier>
        truncateTimeForBlobSignedIdentifier(List<BlobSignedIdentifier> identifiers) {
        if (identifiers == null) {
            return null;
        }
        /*
        We truncate to seconds because the service only supports nanoseconds or seconds, but doing an
        OffsetDateTime.now will only give back milliseconds (more precise fields are zeroed and not serialized). This
        allows for proper serialization with no real detriment to users as sub-second precision on active time for
        signed identifiers is not really necessary.
         */
        for (BlobSignedIdentifier identifier : identifiers) {
            if (identifier.getAccessPolicy() != null && identifier.getAccessPolicy().getStartsOn() != null) {
                identifier.getAccessPolicy()
                    .setStartsOn(identifier.getAccessPolicy().getStartsOn().truncatedTo(ChronoUnit.SECONDS));
            }
            if (identifier.getAccessPolicy() != null && identifier.getAccessPolicy().getExpiresOn() != null) {
                identifier.getAccessPolicy()
                    .setExpiresOn(identifier.getAccessPolicy().getExpiresOn().truncatedTo(ChronoUnit.SECONDS));
            }
        }
        return identifiers;
    }

    /**
     * Maps the generated {@link BlobStorageErrorException} to the public {@link BlobStorageException}, which is the
     * exception type the clients have always thrown. The message is enriched from the deserialized error body (for
     * example, the x-ms-version mismatch hint, which relies on the error's {@code HeaderName}).
     *
     * @param internal The exception thrown by the generated implementation layer.
     * @return The public exception.
     */
    public static BlobStorageException mapToBlobStorageException(BlobStorageErrorException internal) {
        BlobStorageError error = internal.getValue();
        String code = error == null || error.getCode() == null ? null : error.getCode().toString();
        String headerName = error == null ? null : error.getHeaderName();
        return new BlobStorageException(StorageImplUtils.convertStorageExceptionMessage(internal.getMessage(),
            internal.getResponse(), code, headerName), internal.getResponse(), internal.getValue());
    }

    /**
     * Resolves {@link SessionMode#AUTO} to the session mode selected by the client library.
     *
     * @param mode the session mode requested by the caller.
     * @return the resolved session mode.
     */
    public static SessionMode resolveSessionMode(SessionMode mode) {
        return mode == SessionMode.AUTO ? DEFAULT_SESSION_MODE : mode;
    }

    /**
     * Resolves a user-supplied {@link StorageResponseSerializationFormat} to the concrete value
     * to send on the wire. Treats {@code null} and {@link StorageResponseSerializationFormat#AUTO}
     * identically — both yield {@link #DEFAULT_SERIALIZATION_FORMAT}.
     *
     * @param format the format requested by the caller, or {@code null} if unset.
     * @return the concrete {@link StorageResponseSerializationFormat} to send on the wire.
     */
    public static StorageResponseSerializationFormat
        resolveSerializationFormat(StorageResponseSerializationFormat format) {
        if (format == null || format == StorageResponseSerializationFormat.AUTO) {
            return DEFAULT_SERIALIZATION_FORMAT;
        }
        return format;
    }

    /**
     * Copies list blobs options.
     *
     * @param options the listing options to copy, or {@code null}.
     * @return the copied options.
     */
    public static ListBlobsOptions copyListBlobsOptions(ListBlobsOptions options) {
        if (options == null) {
            return new ListBlobsOptions();
        }
        return new ListBlobsOptions().setMaxResultsPerPage(options.getMaxResultsPerPage())
            .setPrefix(options.getPrefix())
            .setStartFrom(options.getStartFrom())
            .setEndBefore(options.getEndBefore())
            .setDetails(options.getDetails())
            .setStorageResponseSerializationFormat(options.getStorageResponseSerializationFormat());
    }

    /**
     * Replaces the requested serialization format with the concrete wire format.
     *
     * @param options the listing options to update.
     */
    public static void applyDefaultsToListBlobsOptions(ListBlobsOptions options) {
        options.setStorageResponseSerializationFormat(
            resolveSerializationFormat(options.getStorageResponseSerializationFormat()));
    }

    /**
     * Validates that {@code endBefore}, when specified, is used with the Apache Arrow response format.
     *
     * @param options the listing options to validate.
     * @throws IllegalArgumentException if {@code endBefore} is specified for a non-Arrow response format.
     */
    public static void validateListBlobsOptions(ListBlobsOptions options) {
        if (options != null
            && options.getEndBefore() != null
            && resolveSerializationFormat(options.getStorageResponseSerializationFormat())
                != StorageResponseSerializationFormat.ARROW) {
            throw new IllegalArgumentException(
                "The endBefore option is only supported when storageResponseSerializationFormat is set to ARROW.");
        }
    }

    /**
     * Serializes an {@link XmlSerializable} request body into XML {@link BinaryData} for the protocol layer.
     * <p>
     * The generated protocol methods take the request body as {@link BinaryData}; the hand-written clients use this
     * to encode the typed model the same way the AutoRest convenience methods did.
     *
     * @param value The value to serialize; may be {@code null}.
     * @return The XML-encoded {@link BinaryData}, or {@code null} when {@code value} is {@code null}.
     */
    public static BinaryData serializeXmlBody(XmlSerializable<?> value) {
        if (value == null) {
            return null;
        }
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            try (XmlWriter xmlWriter = XmlWriter.toStream(stream)) {
                value.toXml(xmlWriter);
                xmlWriter.flush();
            }
            return BinaryData.fromBytes(stream.toByteArray());
        } catch (XMLStreamException e) {
            throw LOGGER.logExceptionAsError(new RuntimeException(e));
        }
    }

    /**
     * Deserializes an XML protocol-response body into the given model.
     * <p>
     * The generated protocol methods return the response body as {@link BinaryData}; the hand-written clients use
     * this to reconstruct the typed model via its generated {@code fromXml(XmlReader)} factory, matching the value
     * the AutoRest convenience methods returned directly.
     *
     * @param data The raw XML body; may be {@code null}.
     * @param deserializer The model's {@code fromXml} factory.
     * @param <T> The deserialized type.
     * @return The deserialized model, or {@code null} when {@code data} is {@code null}.
     */
    public static <T> T deserializeXmlBody(BinaryData data, XmlDeserializer<T> deserializer) {
        if (data == null) {
            return null;
        }
        try (XmlReader xmlReader = XmlReader.fromBytes(data.toBytes())) {
            return deserializer.deserialize(xmlReader);
        } catch (XMLStreamException e) {
            throw LOGGER.logExceptionAsError(new RuntimeException(e));
        }
    }

    /**
     * Functional interface matching the generated {@code fromXml(XmlReader)} factory methods so protocol responses
     * can be deserialized generically.
     *
     * @param <T> The deserialized type.
     */
    @FunctionalInterface
    public interface XmlDeserializer<T> {
        /**
         * Deserializes an instance of {@code T} from the reader.
         *
         * @param reader The {@link XmlReader} positioned at the body.
         * @return The deserialized instance.
         * @throws XMLStreamException If deserialization fails.
         */
        T deserialize(XmlReader reader) throws XMLStreamException;
    }

    /**
     * Maps the public {@link BlobCopySourceTagsMode} onto the generated {@link BlobCopySourceTags}.
     * <p>
     * The spec models the copy source tags mode as a closed enum, so the emitter generates an internal
     * {@code enum} while the shipped public type is an {@link com.azure.core.util.ExpandableStringEnum}. Both carry
     * the same wire values, so the bridge is a value lookup. Remove once the spec exposes the type as an open union
     * named {@code BlobCopySourceTagsMode} for java.
     *
     * @param mode The public copy source tags mode; may be {@code null}.
     * @return The generated equivalent, or {@code null} if {@code mode} is {@code null}.
     */
    public static BlobCopySourceTags toCopySourceTags(BlobCopySourceTagsMode mode) {
        return mode == null ? null : BlobCopySourceTags.fromString(mode.toString());
    }

    private ModelHelper() {
    }
}
