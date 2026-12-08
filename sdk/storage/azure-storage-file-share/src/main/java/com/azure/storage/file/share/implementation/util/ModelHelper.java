// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.storage.file.share.implementation.util;

import com.azure.core.exception.HttpResponseException;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.rest.Response;
import com.azure.core.http.rest.ResponseBase;
import com.azure.core.http.rest.SimpleResponse;
import com.azure.core.util.CoreUtils;
import com.azure.core.util.DateTimeRfc1123;
import com.azure.core.util.UrlBuilder;
import com.azure.core.util.logging.ClientLogger;
import com.azure.core.util.polling.LongRunningOperationStatus;
import com.azure.storage.common.ParallelTransferOptions;
import com.azure.storage.common.Utility;
import com.azure.storage.common.implementation.Constants;
import com.azure.storage.common.implementation.ResourcePath;
import com.azure.storage.common.implementation.StorageImplUtils;
import com.azure.storage.file.share.FileSmbProperties;
import com.azure.storage.file.share.implementation.MessageConstants;
import com.azure.storage.file.share.implementation.accesshelpers.FilePosixPropertiesHelper;
import com.azure.storage.file.share.implementation.accesshelpers.FileSmbPropertiesHelper;
import com.azure.storage.file.share.implementation.accesshelpers.ShareDirectoryInfoHelper;
import com.azure.storage.file.share.implementation.accesshelpers.ShareDirectoryPropertiesHelper;
import com.azure.storage.file.share.implementation.accesshelpers.ShareFileInfoHelper;
import com.azure.storage.file.share.implementation.accesshelpers.ShareFilePropertiesHelper;
import com.azure.storage.file.share.implementation.accesshelpers.ShareFileSymbolicLinkInfoHelper;
import com.azure.storage.file.share.implementation.models.DeleteSnapshotsOptionType;
import com.azure.storage.file.share.implementation.models.DirectoriesCreateHeaders;
import com.azure.storage.file.share.implementation.models.DirectoriesGetPropertiesHeaders;
import com.azure.storage.file.share.implementation.models.DirectoriesSetMetadataHeaders;
import com.azure.storage.file.share.implementation.models.DirectoriesSetPropertiesHeaders;
import com.azure.storage.file.share.implementation.models.FileProperty;
import com.azure.storage.file.share.implementation.models.FilesCreateHardLinkHeaders;
import com.azure.storage.file.share.implementation.models.FilesCreateHeaders;
import com.azure.storage.file.share.implementation.models.FilesCreateSymbolicLinkHeaders;
import com.azure.storage.file.share.implementation.models.FilesDownloadHeaders;
import com.azure.storage.file.share.implementation.models.FilesGetHardLinksHeaders;
import com.azure.storage.file.share.implementation.models.FilesGetPropertiesHeaders;
import com.azure.storage.file.share.implementation.models.FilesGetSymbolicLinkHeaders;
import com.azure.storage.file.share.implementation.models.HardLink;
import com.azure.storage.file.share.implementation.models.HardLinkList;
import com.azure.storage.file.share.implementation.models.FilesSetHttpHeadersHeaders;
import com.azure.storage.file.share.implementation.models.FilesSetMetadataHeaders;
import com.azure.storage.file.share.implementation.models.FilesUploadRangeFromUrlHeaders;
import com.azure.storage.file.share.implementation.models.FilesUploadRangeHeaders;
import com.azure.storage.file.share.implementation.models.InternalShareFileItemProperties;
import com.azure.storage.file.share.implementation.models.ListFilesAndDirectoriesSegmentResponse;
import com.azure.storage.file.share.implementation.models.ShareFileRangeListSegment;
import com.azure.storage.file.share.implementation.models.ShareItemInternal;
import com.azure.storage.file.share.implementation.models.SharePropertiesInternal;
import com.azure.storage.file.share.implementation.models.ShareStats;
import com.azure.storage.file.share.implementation.models.ShareStorageError;
import com.azure.storage.file.share.implementation.models.ShareStorageErrorException;
import com.azure.storage.file.share.implementation.models.SharesCreateSnapshotHeaders;
import com.azure.storage.file.share.implementation.models.SharesGetPropertiesHeaders;
import com.azure.storage.file.share.implementation.models.StringEncoded;
import com.azure.storage.file.share.models.ClearRange;
import com.azure.storage.file.share.models.CopyStatusType;
import com.azure.storage.file.share.models.CopyableFileSmbPropertiesList;
import com.azure.storage.file.share.models.FilePosixProperties;
import com.azure.storage.file.share.models.FileRange;
import com.azure.storage.file.share.models.HandleItem;
import com.azure.storage.file.share.models.LeaseDurationType;
import com.azure.storage.file.share.models.LeaseStateType;
import com.azure.storage.file.share.models.LeaseStatusType;
import com.azure.storage.file.share.models.NtfsFileAttributes;
import com.azure.storage.file.share.models.PermissionCopyModeType;
import com.azure.storage.file.share.models.ShareDirectoryInfo;
import com.azure.storage.file.share.models.ShareDirectoryProperties;
import com.azure.storage.file.share.models.ShareDirectorySetMetadataInfo;
import com.azure.storage.file.share.models.ShareErrorCode;
import com.azure.storage.file.share.models.ShareFileDownloadHeaders;
import com.azure.storage.file.share.models.ShareFileInfo;
import com.azure.storage.file.share.models.ShareFileItem;
import com.azure.storage.file.share.models.ShareFileItemProperties;
import com.azure.storage.file.share.models.ShareFileLink;
import com.azure.storage.file.share.models.ShareFileLinks;
import com.azure.storage.file.share.models.ShareFileMetadataInfo;
import com.azure.storage.file.share.models.ShareFileProperties;
import com.azure.storage.file.share.models.ShareFileRange;
import com.azure.storage.file.share.models.ShareFileRangeList;
import com.azure.storage.file.share.models.ShareFileRangeItem;
import com.azure.storage.file.share.models.ShareFileSymbolicLinkInfo;
import com.azure.storage.file.share.models.ShareFileUploadInfo;
import com.azure.storage.file.share.models.ShareFileUploadRangeFromUrlInfo;
import com.azure.storage.file.share.models.ShareInfo;
import com.azure.storage.file.share.models.ShareItem;
import com.azure.storage.file.share.models.ShareProperties;
import com.azure.storage.file.share.models.ShareRootSquash;
import com.azure.storage.file.share.models.ShareProtocols;
import com.azure.storage.file.share.models.ShareSignedIdentifier;
import com.azure.storage.file.share.models.ShareSnapshotInfo;
import com.azure.storage.file.share.models.ShareSnapshotsDeleteOptionType;
import com.azure.storage.file.share.models.ShareStatistics;
import com.azure.storage.file.share.models.ShareStorageException;
import com.azure.storage.file.share.options.ShareFileCopyOptions;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static com.azure.core.http.HttpHeaderName.LAST_MODIFIED;

public class ModelHelper {
    private static final ClientLogger LOGGER = new ClientLogger(ModelHelper.class);
    private static final long MAX_FILE_PUT_RANGE_BYTES = 4 * Constants.MB;
    private static final int FILE_DEFAULT_NUMBER_OF_BUFFERS = 8;
    public static final long FILE_DEFAULT_BLOCK_SIZE = 4 * 1024 * 1024L;
    public static final long FILE_MAX_PUT_RANGE_SIZE = 4 * Constants.MB;

    private static final HttpHeaderName X_MS_ERROR_CODE = HttpHeaderName.fromString("x-ms-error-code");

    private static final Set<ShareErrorCode> GRACEFUL_DOES_NOT_EXISTS_ERROR_CODES;

    static {
        Set<ShareErrorCode> shareErrorCodes = new HashSet<>();
        shareErrorCodes.add(ShareErrorCode.RESOURCE_NOT_FOUND);
        shareErrorCodes.add(ShareErrorCode.PARENT_NOT_FOUND);
        shareErrorCodes.add(ShareErrorCode.SHARE_NOT_FOUND);
        GRACEFUL_DOES_NOT_EXISTS_ERROR_CODES = Collections.unmodifiableSet(shareErrorCodes);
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

        if (other.getBlockSizeLong() != null) {
            StorageImplUtils.assertInBounds("ParallelTransferOptions.blockSize", other.getBlockSizeLong(), 1,
                MAX_FILE_PUT_RANGE_BYTES);
        }

        if (other.getMaxSingleUploadSizeLong() != null) {
            StorageImplUtils.assertInBounds("ParallelTransferOptions.maxSingleUploadSize",
                other.getMaxSingleUploadSizeLong(), 1, MAX_FILE_PUT_RANGE_BYTES);
        }

        Long blockSize = other.getBlockSizeLong();
        if (blockSize == null) {
            blockSize = MAX_FILE_PUT_RANGE_BYTES;
        }

        Integer maxConcurrency = other.getMaxConcurrency();
        if (maxConcurrency == null) {
            maxConcurrency = FILE_DEFAULT_NUMBER_OF_BUFFERS;
        }

        Long maxSingleUploadSize = other.getMaxSingleUploadSizeLong();
        if (maxSingleUploadSize == null) {
            maxSingleUploadSize = MAX_FILE_PUT_RANGE_BYTES;
        }

        return new ParallelTransferOptions().setBlockSizeLong(blockSize)
            .setMaxConcurrency(maxConcurrency)
            .setProgressListener(other.getProgressListener())
            .setMaxSingleUploadSizeLong(maxSingleUploadSize);
    }

    /**
     * Converts an internal type to a public type.
     *
     * @param option {@link ShareSnapshotsDeleteOptionType}
     * @return {@link DeleteSnapshotsOptionType}
     */
    public static DeleteSnapshotsOptionType toDeleteSnapshotsOptionType(ShareSnapshotsDeleteOptionType option) {
        if (option == null) {
            return null;
        }
        switch (option) {
            case INCLUDE:
                return DeleteSnapshotsOptionType.INCLUDE;

            case INCLUDE_WITH_LEASED:
                return DeleteSnapshotsOptionType.INCLUDE_LEASED;

            default:
                throw LOGGER.logExceptionAsError(new IllegalArgumentException("Invalid " + option.getClass()));
        }
    }

    /**
     * Transforms {@link ShareItemInternal} into a public {@link ShareItem}.
     *
     * @param shareItemInternal {@link ShareItemInternal}
     * @return {@link ShareItem}
     */
    public static ShareItem populateShareItem(ShareItemInternal shareItemInternal) {
        ShareItem item = new ShareItem();
        item.setName(shareItemInternal.getName());
        item.setSnapshot(shareItemInternal.getSnapshot());
        item.setDeleted(shareItemInternal.isDeleted());
        item.setVersion(shareItemInternal.getVersion());
        item.setProperties(populateShareProperties(shareItemInternal.getProperties()));
        // SharePropertiesInternal carries no metadata (unlike the AutoRest swagger); source it from the share item.
        item.getProperties().setMetadata(shareItemInternal.getMetadata());
        item.setMetadata(shareItemInternal.getMetadata());
        return item;
    }

    /**
     * Transforms {@link SharePropertiesInternal} into a public {@link ShareProperties}.
     *
     * @param sharePropertiesInternal {@link SharePropertiesInternal}
     * @return {@link ShareProperties}
     */
    public static ShareProperties populateShareProperties(SharePropertiesInternal sharePropertiesInternal) {
        ShareProperties properties = new ShareProperties();
        properties.setCreationTime(sharePropertiesInternal.getCreationTime());
        properties.setLastModified(sharePropertiesInternal.getLastModified());
        properties.setETag(sharePropertiesInternal.getETag());
        properties.setQuota(sharePropertiesInternal.getQuota());
        properties.setProvisionedIops(sharePropertiesInternal.getProvisionedIops());
        properties.setProvisionedIngressMBps(sharePropertiesInternal.getProvisionedIngressMBps());
        properties.setProvisionedEgressMBps(sharePropertiesInternal.getProvisionedEgressMBps());
        properties.setNextAllowedQuotaDowngradeTime(sharePropertiesInternal.getNextAllowedQuotaDowngradeTime());
        properties.setDeletedTime(sharePropertiesInternal.getDeletedTime());
        properties.setRemainingRetentionDays(sharePropertiesInternal.getRemainingRetentionDays());
        properties.setAccessTier(sharePropertiesInternal.getAccessTier());
        properties.setAccessTierChangeTime(sharePropertiesInternal.getAccessTierChangeTime());
        properties.setAccessTierTransitionState(sharePropertiesInternal.getAccessTierTransitionState());
        properties.setLeaseStatus(sharePropertiesInternal.getLeaseStatus());
        properties.setLeaseState(sharePropertiesInternal.getLeaseState());
        properties.setLeaseDuration(sharePropertiesInternal.getLeaseDuration());
        properties.setProtocols(parseShareProtocols(sharePropertiesInternal.getEnabledProtocols()));
        properties.setRootSquash(sharePropertiesInternal.getRootSquash());
        properties.setProvisionedBandwidthMiBps(sharePropertiesInternal.getProvisionedBandwidthMiBps());
        properties
            .setSnapshotVirtualDirectoryAccessEnabled(sharePropertiesInternal.isEnableSnapshotVirtualDirectoryAccess());
        properties.setSmbDirectoryLeaseEnabled(sharePropertiesInternal.isEnableSmbDirectoryLease());
        properties.setPaidBurstingEnabled(sharePropertiesInternal.isPaidBurstingEnabled());
        properties.setPaidBurstingMaxIops(sharePropertiesInternal.getPaidBurstingMaxIops());
        properties.setPaidBurstingMaxBandwidthMibps(sharePropertiesInternal.getPaidBurstingMaxBandwidthMibps());
        properties.setIncludedBurstIops(sharePropertiesInternal.getIncludedBurstIops());
        properties.setMaxBurstCreditsForIops(sharePropertiesInternal.getMaxBurstCreditsForIops());
        properties.setNextAllowedProvisionedIopsDowngradeTime(
            sharePropertiesInternal.getNextAllowedProvisionedIopsDowngradeTime());
        properties.setNextAllowedProvisionedBandwidthDowngradeTime(
            sharePropertiesInternal.getNextAllowedProvisionedBandwidthDowngradeTime());

        return properties;
    }

    /**
     * Parses a {@code String} into a {@code ShareProtocols}. Unrecognized protocols will be ignored.
     *
     * @param str The string to parse.
     * @return A {@code ShareProtocols} represented by the string.
     */
    public static ShareProtocols parseShareProtocols(String str) {
        if (str == null) {
            return null;
        }

        ShareProtocols protocols = new ShareProtocols();
        for (String s : str.split(",")) {
            switch (s) {
                case Constants.HeaderConstants.SMB_PROTOCOL:
                    protocols.setSmbEnabled(true);
                    break;

                case Constants.HeaderConstants.NFS_PROTOCOL:
                    protocols.setNfsEnabled(true);
                    break;

                default:
                    // Ignore unknown options
            }
        }
        return protocols;
    }

    /**
     * Maps the generated download response headers to the public {@link ShareFileDownloadHeaders}. {@code Content-Type}
     * and the error code are read from the raw headers: the spec models the download {@code Content-Type} as a constant
     * body media type, so the generated headers model omits it, and the error code is not part of the download
     * response headers.
     *
     * @param headers The generated download response headers.
     * @param rawHeaders The raw response headers.
     * @return The public download headers, or {@code null} if {@code headers} is {@code null}.
     */
    public static ShareFileDownloadHeaders transformFileDownloadHeaders(FilesDownloadHeaders headers,
        HttpHeaders rawHeaders) {
        if (headers == null) {
            return null;
        }

        return new ShareFileDownloadHeaders().setLastModified(headers.getLastModified())
            .setMetadata(headers.getMetadata())
            .setContentLength(headers.getContentLength())
            .setContentType(rawHeaders.getValue(HttpHeaderName.CONTENT_TYPE))
            .setContentRange(headers.getContentRange())
            .setETag(headers.getEtag())
            .setContentMd5(headers.getContentMD5())
            .setContentEncoding(headers.getContentEncoding())
            .setCacheControl(headers.getCacheControl())
            .setContentDisposition(headers.getContentDisposition())
            .setContentLanguage(headers.getContentLanguage())
            .setRequestId(headers.getRequestId())
            .setVersion(headers.getVersion())
            .setAcceptRanges(headers.getAcceptRanges())
            .setDateProperty(headers.getDate())
            .setCopyCompletionTime(headers.getCopyCompletionTime())
            .setCopyStatusDescription(headers.getCopyStatusDescription())
            .setCopyId(headers.getCopyId())
            .setCopyProgress(headers.getCopyProgress())
            .setCopySource(headers.getCopySource())
            .setCopyStatus(headers.getCopyStatus())
            .setFileContentMd5(headers.getFileContentMD5())
            .setIsServerEncrypted(headers.isServerEncrypted())
            .setFileAttributes(headers.getFileAttributes())
            .setFileCreationTime(headers.getFileCreationTime())
            .setFileLastWriteTime(headers.getFileLastWriteTime())
            .setFileChangeTime(headers.getFileChangeTime())
            .setFilePermissionKey(headers.getFilePermissionKey())
            .setFileId(headers.getFileId())
            .setFileParentId(headers.getFileParentId())
            .setLeaseDuration(headers.getLeaseDuration())
            .setLeaseState(headers.getLeaseState())
            .setLeaseStatus(headers.getLeaseStatus())
            .setErrorCode(rawHeaders.getValue(X_MS_ERROR_CODE));
    }

    public static String getETag(HttpHeaders headers) {
        return headers.getValue(HttpHeaderName.ETAG);
    }

    public static ShareFileItemProperties transformFileProperty(FileProperty property) {
        if (property == null) {
            return null;
        }
        return new InternalShareFileItemProperties(property.getCreationTime(), property.getLastAccessTime(),
            property.getLastWriteTime(), property.getChangeTime(), property.getLastModified(), property.getETag());
    }

    public static HandleItem
        transformHandleItem(com.azure.storage.file.share.implementation.models.HandleItem handleItem) {
        return new HandleItem().setHandleId(handleItem.getHandleId())
            .setPath(decodeName(handleItem.getPath())) // handles decoding path if path is encoded
            .setSessionId(handleItem.getSessionId())
            .setClientIp(handleItem.getClientIp())
            .setFileId(handleItem.getFileId())
            .setParentId(handleItem.getParentId())
            .setLastReconnectTime(handleItem.getLastReconnectTime())
            .setOpenTime(handleItem.getOpenTime())
            .setAccessRights(handleItem.getAccessRightList())
            .setClientName(handleItem.getClientName());
    }

    public static List<HandleItem>
        transformHandleItems(List<com.azure.storage.file.share.implementation.models.HandleItem> handleItems) {
        List<HandleItem> result = new ArrayList<>();
        // The generated azure-xml model leaves the handle list null when the response has no Handle entries.
        if (handleItems != null) {
            handleItems.forEach(item -> {
                result.add(transformHandleItem(item));
            });
        }
        return result;
    }

    public static String decodeName(StringEncoded stringEncoded) {
        if (stringEncoded.isEncoded() != null && stringEncoded.isEncoded()) {
            try {
                return URLDecoder.decode(stringEncoded.getContent(), StandardCharsets.UTF_8.name());
            } catch (UnsupportedEncodingException e) {
                throw LOGGER.logExceptionAsError(new IllegalStateException(e));
            }
        } else {
            return stringEncoded.getContent();
        }
    }

    /**
     * Builds the {@code x-ms-file-rename-source} value from a client resource URL whose path is the raw (unencoded)
     * share and resource path, such as the value returned by {@code ShareFileClient#getFileUrl()}.
     * <p>
     * The path is percent-encoded exactly once and is never URL-decoded first, so a literal {@code %} in a file name
     * is preserved. The scheme, host, port, and query are left unchanged. Do not use this for caller-supplied URLs,
     * which may already be percent-encoded; those use {@code Utility#encodeUrlPath(String)}.
     *
     * @param rawResourceUrl The resource URL with a raw, unencoded path.
     * @return The rename source URL with its path encoded once.
     */
    public static String encodeRenameSourceUrl(String rawResourceUrl) {
        UrlBuilder builder = UrlBuilder.parse(rawResourceUrl);
        String path = builder.getPath();
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        builder.setPath(Utility.urlEncode(path));
        return builder.toString();
    }

    /**
     * Verifies that the file permission and file permission key are not both set and if the file permission is set,
     * the file permission is of valid length.
     * @param filePermission The file permission.
     * @param filePermissionKey The file permission key.
     * @throws IllegalArgumentException for invalid file permission or file permission keys.
     */
    public static void validateFilePermissionAndKey(String filePermission, String filePermissionKey) {
        if (filePermission != null && filePermissionKey != null) {
            throw LOGGER.logExceptionAsError(
                new IllegalArgumentException(MessageConstants.FILE_PERMISSION_FILE_PERMISSION_KEY_INVALID));
        }

        if (filePermission != null) {
            StorageImplUtils.assertInBounds("filePermission", filePermission.getBytes(StandardCharsets.UTF_8).length, 0,
                8 * Constants.KB);
        }
    }

    public static boolean checkDoesNotExistStatusCode(Throwable t) {
        if (t instanceof ShareStorageException) {
            ShareStorageException s = (ShareStorageException) t;
            return s.getStatusCode() == 404 && GRACEFUL_DOES_NOT_EXISTS_ERROR_CODES.contains(s.getErrorCode());
            /* HttpResponseException - azure-core returns a plain HttpResponseException instead of the declared
             ShareStorageErrorException when the error body cannot be deserialized, so it is not mapped to
             ShareStorageException by the implementation layer. Fall back to the x-ms-error-code header. */
        } else if (t instanceof HttpResponseException) {
            HttpResponseException h = (HttpResponseException) t;
            String errorCode = h.getResponse().getHeaderValue(X_MS_ERROR_CODE);
            return h.getResponse().getStatusCode() == 404
                && errorCode != null
                && GRACEFUL_DOES_NOT_EXISTS_ERROR_CODES.stream()
                    .map(ShareErrorCode::toString)
                    .anyMatch(errorCode::equals);
        } else {
            return false;
        }
    }

    public static Response<ShareFileInfo> createFileInfoResponse(Response<FilesCreateHeaders> response) {
        String eTag = response.getValue().getEtag();
        OffsetDateTime lastModified = response.getValue().getLastModified();
        boolean isServerEncrypted = response.getValue().isRequestServerEncrypted();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareFileInfo shareFileInfo
            = ShareFileInfoHelper.create(eTag, lastModified, isServerEncrypted, smbProperties, posixProperties);
        return new SimpleResponse<>(response, shareFileInfo);
    }

    public static Response<ShareFileProperties>
        getPropertiesResponse(final Response<FilesGetPropertiesHeaders> response) {
        FilesGetPropertiesHeaders headers = response.getValue();
        String eTag = headers.getEtag();
        OffsetDateTime lastModified = headers.getLastModified();
        Map<String, String> metadata = headers.getMetadata();
        String fileType = "File";
        Long contentLength = headers.getContentLength();
        String contentType = headers.getContentType();
        byte[] contentMD5 = headers.getContentMD5();
        String contentEncoding = headers.getContentEncoding();
        String cacheControl = headers.getCacheControl();
        String contentDisposition = headers.getContentDisposition();
        LeaseStatusType leaseStatusType = headers.getLeaseStatus();
        LeaseStateType leaseStateType = headers.getLeaseState();
        LeaseDurationType leaseDurationType = headers.getLeaseDuration();
        OffsetDateTime copyCompletionTime = headers.getCopyCompletionTime();
        String copyStatusDescription = headers.getCopyStatusDescription();
        String copyId = headers.getCopyId();
        String copyProgress = headers.getCopyProgress();
        String copySource = headers.getCopySource();
        CopyStatusType copyStatus = headers.getCopyStatus();
        Boolean isServerEncrypted = headers.isServerEncrypted();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareFileProperties shareFileProperties = ShareFilePropertiesHelper.create(eTag, lastModified, metadata,
            fileType, contentLength, contentType, headers.getContentLanguage(), contentMD5, contentEncoding,
            cacheControl, contentDisposition, leaseStatusType, leaseStateType, leaseDurationType, copyCompletionTime,
            copyStatusDescription, copyId, copyProgress, copySource, copyStatus, isServerEncrypted, smbProperties,
            posixProperties, headers.getFileName());
        return new SimpleResponse<>(response, shareFileProperties);
    }

    public static Response<ShareFileInfo> setPropertiesResponse(final Response<FilesSetHttpHeadersHeaders> response) {
        String eTag = response.getValue().getEtag();
        OffsetDateTime lastModified = response.getValue().getLastModified();
        boolean isServerEncrypted = response.getValue().isRequestServerEncrypted();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareFileInfo shareFileInfo
            = ShareFileInfoHelper.create(eTag, lastModified, isServerEncrypted, smbProperties, posixProperties);
        return new SimpleResponse<>(response, shareFileInfo);
    }

    public static Response<ShareFileMetadataInfo>
        setMetadataResponse(final Response<FilesSetMetadataHeaders> response) {
        String eTag = response.getValue().getEtag();
        Boolean isServerEncrypted = response.getValue().isRequestServerEncrypted();
        ShareFileMetadataInfo shareFileMetadataInfo = new ShareFileMetadataInfo(eTag, isServerEncrypted);
        return new SimpleResponse<>(response, shareFileMetadataInfo);
    }

    public static void validateCopyFlagAndSmbProperties(ShareFileCopyOptions options,
        FileSmbProperties tempSmbProperties) {
        // check if only copy flag or smb properties are set (not both)
        CopyableFileSmbPropertiesList list = options.getSmbPropertiesToCopy() == null
            ? new CopyableFileSmbPropertiesList()
            : options.getSmbPropertiesToCopy();
        if (list.isFileAttributes() && tempSmbProperties.getNtfsFileAttributes() != null) {
            throw LOGGER.logExceptionAsError(new IllegalArgumentException(
                "Both CopyableFileSmbPropertiesList.isSetFileAttributes and smbProperties.ntfsFileAttributes cannot be set."));
        }
        if (list.isCreatedOn() && tempSmbProperties.getFileCreationTime() != null) {
            throw LOGGER.logExceptionAsError(new IllegalArgumentException(
                "Both CopyableFileSmbPropertiesList.isSetCreatedOn and smbProperties.fileCreationTime cannot be set."));
        }
        if (list.isLastWrittenOn() && tempSmbProperties.getFileLastWriteTime() != null) {
            throw LOGGER.logExceptionAsError(new IllegalArgumentException(
                "Both CopyableFileSmbPropertiesList.isSetLastWrittenOn and smbProperties.fileLastWriteTime cannot be set."));
        }
        if (list.isChangedOn() && tempSmbProperties.getFileChangeTime() != null) {
            throw LOGGER.logExceptionAsError(new IllegalArgumentException(
                "Both CopyableFileSmbPropertiesList.isSetChangedOn and smbProperties.fileChangeTime cannot be set."));
        }
    }

    /**
     * Validates the options of a file copy before it's sent.
     * <p>
     * With {@link PermissionCopyModeType#SOURCE} or no permission copy mode, neither a file permission nor a file
     * permission key may be set, as the service only accepts them with {@link PermissionCopyModeType#OVERRIDE}. With
     * {@code OVERRIDE}, the file permission and file permission key are mutually exclusive. A copy flag and its
     * corresponding SMB property may not both be set.
     *
     * @param options The copy options.
     * @param smbProperties The SMB properties of the copy.
     * @throws IllegalArgumentException If the options are invalid.
     */
    public static void validateCopyOptions(ShareFileCopyOptions options, FileSmbProperties smbProperties) {
        if (options.getPermissionCopyModeType() == PermissionCopyModeType.OVERRIDE) {
            validateFilePermissionAndKey(options.getFilePermission(), smbProperties.getFilePermissionKey());
        } else if (options.getFilePermission() != null || smbProperties.getFilePermissionKey() != null) {
            throw LOGGER.logExceptionAsError(new IllegalArgumentException(
                "File permission and file permission key can not be set when PermissionCopyModeType is source or null"));
        }

        validateCopyFlagAndSmbProperties(options, smbProperties);
    }

    public static Response<ShareFileUploadInfo> transformUploadResponse(Response<FilesUploadRangeHeaders> response) {
        FilesUploadRangeHeaders headers = response.getValue();
        ShareFileUploadInfo shareFileUploadInfo = new ShareFileUploadInfo(headers.getEtag(), headers.getLastModified(),
            headers.getContentMD5(), headers.isRequestServerEncrypted());
        return new SimpleResponse<>(response, shareFileUploadInfo);
    }

    public static Response<ShareInfo> mapToShareInfoResponse(Response<?> response) {
        String eTag = getETag(response.getHeaders());
        OffsetDateTime lastModified = new DateTimeRfc1123(response.getHeaders().getValue(LAST_MODIFIED)).getDateTime();
        return new SimpleResponse<>(response.getRequest(), response.getStatusCode(), response.getHeaders(),
            new ShareInfo(eTag, lastModified));
    }

    public static Response<ShareProperties> mapGetPropertiesResponse(Response<SharesGetPropertiesHeaders> response) {
        SharesGetPropertiesHeaders headers = response.getValue();
        ShareProperties shareProperties = new ShareProperties().setETag(headers.getEtag())
            .setCreationTime(headers.getCreationTime())
            .setLastModified(headers.getLastModified())
            .setMetadata(headers.getMetadata())
            .setQuota(headers.getQuota())
            .setNextAllowedQuotaDowngradeTime(headers.getNextAllowedQuotaDowngradeTime())
            .setProvisionedEgressMBps(
                headers.getProvisionedEgressMBps() == null ? null : headers.getProvisionedEgressMBps().intValue())
            .setProvisionedIngressMBps(
                headers.getProvisionedIngressMBps() == null ? null : headers.getProvisionedIngressMBps().intValue())
            .setProvisionedBandwidthMiBps(headers.getProvisionedBandwidthMibps() == null
                ? null
                : headers.getProvisionedBandwidthMibps().intValue())
            .setProvisionedIops(headers.getProvisionedIops() == null ? null : headers.getProvisionedIops().intValue())
            .setLeaseDuration(headers.getLeaseDuration())
            .setLeaseState(headers.getLeaseState())
            .setLeaseStatus(headers.getLeaseStatus())
            .setAccessTier(headers.getAccessTier())
            .setAccessTierChangeTime(headers.getAccessTierChangeTime())
            .setAccessTierTransitionState(headers.getAccessTierTransitionState())
            .setProtocols(ModelHelper.parseShareProtocols(headers.getEnabledProtocols()))
            .setSnapshotVirtualDirectoryAccessEnabled(headers.isEnableSnapshotVirtualDirectoryAccess())
            .setPaidBurstingEnabled(headers.isPaidBurstingEnabled())
            .setPaidBurstingMaxIops(headers.getPaidBurstingMaxIops())
            .setPaidBurstingMaxBandwidthMibps(headers.getPaidBurstingMaxBandwidthMibps())
            .setRootSquash(headers.getRootSquash() == null ? null : ShareRootSquash.fromString(headers.getRootSquash()))
            .setIncludedBurstIops(headers.getIncludedBurstIops())
            .setMaxBurstCreditsForIops(headers.getMaxBurstCreditsForIops())
            .setNextAllowedProvisionedIopsDowngradeTime(headers.getNextAllowedProvisionedIopsDowngradeTime())
            .setNextAllowedProvisionedBandwidthDowngradeTime(headers.getNextAllowedProvisionedBandwidthDowngradeTime())
            .setSmbDirectoryLeaseEnabled(headers.isEnableSmbDirectoryLease())
            .setChangeFeedEnabled(headers.isEnableChangeFeed())
            .setChangeFeedBlobContainerName(headers.getChangeFeedBlobContainerName())
            .setChangeFeedRetentionInDays(headers.getChangeFeedRetentionInDays());

        return new SimpleResponse<>(response, shareProperties);
    }

    public static Response<ShareStatistics> mapGetStatisticsResponse(Response<ShareStats> response) {
        return new SimpleResponse<>(response, new ShareStatistics(response.getValue().getShareUsageBytes()));
    }

    public static Response<ShareFileUploadRangeFromUrlInfo>
        mapUploadRangeFromUrlResponse(final Response<FilesUploadRangeFromUrlHeaders> response) {
        FilesUploadRangeFromUrlHeaders headers = response.getValue();
        String eTag = headers.getEtag();
        OffsetDateTime lastModified = headers.getLastModified();
        Boolean isServerEncrypted = headers.isRequestServerEncrypted();
        ShareFileUploadRangeFromUrlInfo shareFileUploadRangeFromUrlInfo
            = new ShareFileUploadRangeFromUrlInfo(eTag, lastModified, isServerEncrypted);
        return new SimpleResponse<>(response, shareFileUploadRangeFromUrlInfo);
    }

    public static Response<ShareSnapshotInfo>
        mapCreateSnapshotResponse(Response<SharesCreateSnapshotHeaders> response) {
        SharesCreateSnapshotHeaders headers = response.getValue();
        ShareSnapshotInfo snapshotInfo
            = new ShareSnapshotInfo(headers.getSnapshot(), headers.getEtag(), headers.getLastModified());

        return new SimpleResponse<>(response, snapshotInfo);
    }

    public static Response<ShareDirectoryInfo>
        mapShareDirectoryInfo(final Response<DirectoriesCreateHeaders> response) {
        String eTag = response.getValue().getEtag();
        OffsetDateTime lastModified = response.getValue().getLastModified();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareDirectoryInfo shareDirectoryInfo
            = ShareDirectoryInfoHelper.create(eTag, lastModified, smbProperties, posixProperties);
        return new SimpleResponse<>(response, shareDirectoryInfo);
    }

    public static Response<ShareDirectoryProperties>
        mapShareDirectoryPropertiesResponse(Response<DirectoriesGetPropertiesHeaders> response) {
        DirectoriesGetPropertiesHeaders headers = response.getValue();
        Map<String, String> metadata = headers.getMetadata();
        String eTag = headers.getEtag();
        OffsetDateTime offsetDateTime = headers.getLastModified();
        boolean isServerEncrypted = headers.isServerEncrypted();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareDirectoryProperties shareDirectoryProperties = ShareDirectoryPropertiesHelper.create(metadata, eTag,
            offsetDateTime, isServerEncrypted, smbProperties, posixProperties, headers.getFileName());
        return new SimpleResponse<>(response, shareDirectoryProperties);
    }

    public static Response<ShareDirectoryInfo>
        mapSetPropertiesResponse(final Response<DirectoriesSetPropertiesHeaders> response) {
        String eTag = response.getValue().getEtag();
        OffsetDateTime lastModified = response.getValue().getLastModified();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareDirectoryInfo shareDirectoryInfo
            = ShareDirectoryInfoHelper.create(eTag, lastModified, smbProperties, posixProperties);
        return new SimpleResponse<>(response, shareDirectoryInfo);
    }

    public static Response<ShareDirectorySetMetadataInfo>
        setShareDirectoryMetadataResponse(final Response<DirectoriesSetMetadataHeaders> response) {
        String eTag = response.getValue().getEtag();
        boolean isServerEncrypted = response.getValue().isRequestServerEncrypted();
        ShareDirectorySetMetadataInfo shareDirectorySetMetadataInfo
            = new ShareDirectorySetMetadataInfo(eTag, isServerEncrypted);
        return new SimpleResponse<>(response, shareDirectorySetMetadataInfo);
    }

    public static List<ShareFileItem>
        convertResponseAndGetNumOfResults(Response<ListFilesAndDirectoriesSegmentResponse> res) {
        Set<ShareFileItem> shareFileItems = new TreeSet<>(Comparator.comparing(ShareFileItem::getName));
        if (res.getValue().getSegment() != null) {
            // The generated azure-xml model leaves these lists null when the response has no Directory/File entries.
            if (res.getValue().getSegment().getDirectoryItems() != null) {
                res.getValue()
                    .getSegment()
                    .getDirectoryItems()
                    .forEach(directoryItem -> shareFileItems
                        .add(new ShareFileItem(ModelHelper.decodeName(directoryItem.getName()), true,
                            directoryItem.getFileId(), ModelHelper.transformFileProperty(directoryItem.getProperties()),
                            NtfsFileAttributes.toAttributes(directoryItem.getAttributes()),
                            directoryItem.getPermissionKey(), null)));
            }

            if (res.getValue().getSegment().getFileItems() != null) {
                res.getValue()
                    .getSegment()
                    .getFileItems()
                    .forEach(
                        fileItem -> shareFileItems.add(new ShareFileItem(ModelHelper.decodeName(fileItem.getName()),
                            false, fileItem.getFileId(), ModelHelper.transformFileProperty(fileItem.getProperties()),
                            NtfsFileAttributes.toAttributes(fileItem.getAttributes()), fileItem.getPermissionKey(),
                            fileItem.getProperties().getContentLength())));
            }
        }

        return new ArrayList<>(shareFileItems);
    }

    public static Response<ShareFileInfo> createHardLinkResponse(final Response<FilesCreateHardLinkHeaders> response) {
        String eTag = response.getValue().getEtag();
        OffsetDateTime lastModified = response.getValue().getLastModified();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareFileInfo shareFileInfo
            = ShareFileInfoHelper.create(eTag, lastModified, null, smbProperties, posixProperties);
        return new SimpleResponse<>(response, shareFileInfo);
    }

    public static Response<ShareFileInfo>
        createSymbolicLinkResponse(final Response<FilesCreateSymbolicLinkHeaders> response) {
        String eTag = response.getValue().getEtag();
        OffsetDateTime lastModified = response.getValue().getLastModified();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareFileInfo shareFileInfo
            = ShareFileInfoHelper.create(eTag, lastModified, null, smbProperties, posixProperties);
        return new SimpleResponse<>(response, shareFileInfo);
    }

    public static Response<ShareFileSymbolicLinkInfo>
        getSymbolicLinkResponse(final Response<FilesGetSymbolicLinkHeaders> response) {
        String eTag = response.getValue().getEtag();
        OffsetDateTime lastModified = response.getValue().getLastModified();
        String linkText = response.getValue().getLinkText();
        ShareFileSymbolicLinkInfo shareFileSymbolicLinkInfo
            = ShareFileSymbolicLinkInfoHelper.create(eTag, lastModified, linkText);
        return new SimpleResponse<>(response, shareFileSymbolicLinkInfo);
    }

    public static List<ShareSignedIdentifier>
        truncateAccessPolicyPermissionsToSeconds(List<ShareSignedIdentifier> permissions) {
        /*
        We truncate to seconds because the service only supports nanoseconds or seconds, but doing an
        OffsetDateTime.now will only give back milliseconds (more precise fields are zeroed and not serialized). This
        allows for proper serialization with no real detriment to users as sub-second precision on active time for
        signed identifiers is not really necessary.
         */
        if (permissions != null) {
            for (ShareSignedIdentifier permission : permissions) {
                if (permission.getAccessPolicy() != null && permission.getAccessPolicy().getStartsOn() != null) {
                    permission.getAccessPolicy()
                        .setStartsOn(permission.getAccessPolicy().getStartsOn().truncatedTo(ChronoUnit.SECONDS));
                }
                if (permission.getAccessPolicy() != null && permission.getAccessPolicy().getExpiresOn() != null) {
                    permission.getAccessPolicy()
                        .setExpiresOn(permission.getAccessPolicy().getExpiresOn().truncatedTo(ChronoUnit.SECONDS));
                }
            }
        }
        return permissions;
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

    /**
     * Maps the generated {@link ShareStorageErrorException} to the public {@link ShareStorageException}, which is the
     * exception type the clients have always thrown. The message is enriched from the deserialized error body (for
     * example, the x-ms-version mismatch hint, which relies on the error's {@code HeaderName}).
     *
     * @param internal The exception thrown by the generated implementation layer.
     * @return The public exception.
     */
    public static ShareStorageException mapToShareStorageException(ShareStorageErrorException internal) {
        ShareStorageError error = internal.getValue();
        String code = error == null || error.getCode() == null ? null : error.getCode().toString();
        String headerName = error == null ? null : error.getHeaderName();
        return new ShareStorageException(StorageImplUtils.convertStorageExceptionMessage(internal.getMessage(),
            internal.getResponse(), code, headerName), internal.getResponse(), internal.getValue());
    }

    /**
     * Creates the {@link ResourcePath} of a File Share resource, preserving the File Share clients' segment handling:
     * a {@code null} segment is skipped and one leading {@code '/'} is removed from each segment, so
     * {@code getFileClient("/dir/file")} addresses {@code share/dir%2Ffile}.
     *
     * @param accountUrl The client's account URL.
     * @param segments The unencoded segments, such as the share name then the file or directory path.
     * @return The {@link ResourcePath} of the resource.
     */
    public static ResourcePath shareResourcePath(String accountUrl, String... segments) {
        List<String> normalized = new ArrayList<>(segments.length);
        for (String segment : segments) {
            if (segment != null) {
                normalized.add(segment.startsWith("/") ? segment.substring(1) : segment);
            }
        }
        return ResourcePath.of(accountUrl, normalized.toArray(new String[0]));
    }

    /**
     * Gets the {@link ResourcePath} a file or directory client sends its requests to: the share plus the
     * {@code fileid} query parameter when the client is addressed by file ID, otherwise {@code {share}/{path}}.
     *
     * @param accountUrl The client's account URL.
     * @param shareName The share name.
     * @param path The file or directory path within the share; empty for the share's root directory.
     * @param fileId The file ID, or {@code null}/empty when the client is addressed by path.
     * @return The {@link ResourcePath} of the file or directory.
     */
    public static ResourcePath fileOrDirectoryResourcePath(String accountUrl, String shareName, String path,
        String fileId) {
        return CoreUtils.isNullOrEmpty(fileId)
            ? shareResourcePath(accountUrl, shareName, path)
            : shareResourcePath(accountUrl, shareName).withQueryParameter("fileid", fileId);
    }

    /**
     * Converts the ranges of a {@link ShareFileRangeList} into {@link ShareFileRange}s.
     *
     * @param rangeList The range list returned by the service.
     * @return The ranges, or an empty list if the service returned none.
     */
    public static List<ShareFileRange> toShareFileRanges(ShareFileRangeList rangeList) {
        if (rangeList == null || rangeList.getRanges() == null) {
            return Collections.emptyList();
        }
        List<ShareFileRange> ranges = new ArrayList<>(rangeList.getRanges().size());
        for (FileRange r : rangeList.getRanges()) {
            ranges.add(new ShareFileRange(r.getStart(), r.getEnd()));
        }
        return ranges;
    }

    /**
     * Converts a page of the paginated range list into a list of {@link ShareFileRangeItem}s, optionally including
     * cleared ranges (only present on diff responses).
     *
     * @param rangeList The range list page returned by the service.
     * @param includeClearRanges Whether to include cleared ranges. Should be {@code true} only for diff responses.
     * @return The combined list of {@link ShareFileRangeItem}s.
     */
    public static List<ShareFileRangeItem> toShareFileRangeItems(ShareFileRangeListSegment rangeList,
        boolean includeClearRanges) {
        List<ShareFileRangeItem> ranges = new ArrayList<>();
        if (rangeList.getRanges() != null) {
            for (FileRange r : rangeList.getRanges()) {
                ranges.add(new ShareFileRangeItem(new ShareFileRange(r.getStart(), r.getEnd()), false));
            }
        }
        if (includeClearRanges && rangeList.getClearRanges() != null) {
            for (ClearRange r : rangeList.getClearRanges()) {
                ranges.add(new ShareFileRangeItem(new ShareFileRange(r.getStart(), r.getEnd()), true));
            }
        }
        return ranges;
    }

    public static Response<ShareFileLinks>
        getFileLinksResponse(ResponseBase<FilesGetHardLinksHeaders, HardLinkList> response) {
        FilesGetHardLinksHeaders headers = response.getDeserializedHeaders();
        FileSmbProperties smbProperties = FileSmbPropertiesHelper.create(response.getHeaders());
        FilePosixProperties posixProperties = FilePosixPropertiesHelper.create(response.getHeaders());
        ShareFileProperties properties
            = ShareFilePropertiesHelper.create(headers.getEtag(), headers.getLastModified(), headers.getMetadata(),
                "File", headers.getFileContentLength(), headers.getFileContentType(), headers.getFileContentLanguage(),
                headers.getFileContentMD5(), headers.getFileContentEncoding(), headers.getFileCacheControl(),
                headers.getFileContentDisposition(), headers.getLeaseStatus(), headers.getLeaseState(),
                headers.getLeaseDuration(), headers.getCopyCompletionTime(), headers.getCopyStatusDescription(),
                headers.getCopyId(), headers.getCopyProgress(), headers.getCopySource(), headers.getCopyStatus(),
                headers.isServerEncrypted(), smbProperties, posixProperties, headers.getFileName());
        List<ShareFileLink> links = new ArrayList<>();
        HardLinkList hardLinkList = response.getValue();
        if (hardLinkList != null && hardLinkList.getHardLinks() != null) {
            for (HardLink hardLink : hardLinkList.getHardLinks()) {
                StringEncoded encodedFileName = hardLink.getFileName();
                links.add(new ShareFileLink(hardLink.getParentId(),
                    encodedFileName == null ? null : decodeName(encodedFileName)));
            }
        }
        return new SimpleResponse<>(response, new ShareFileLinks(properties, links));
    }

    /**
     * Determines whether a failure is a 409 Conflict that the service answered with the given error code.
     *
     * <p>The status code alone does not say why the service refused a request: it also answers 409 for reasons such as
     * ShareBeingDeleted or ResourceTypeMismatch. Methods that treat a conflict as "already exists" use this so that
     * other conflicts still fail.</p>
     *
     * @param throwable The failure.
     * @param errorCode The error code of the conflict to match.
     * @return Whether the failure is a {@link ShareStorageException} with status code 409 and the given error code.
     */
    public static boolean isConflictWithErrorCode(Throwable throwable, ShareErrorCode errorCode) {
        if (!(throwable instanceof ShareStorageException)) {
            return false;
        }
        ShareStorageException e = (ShareStorageException) throwable;
        return e.getStatusCode() == 409 && errorCode.equals(e.getErrorCode());
    }
}
