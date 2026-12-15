// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.cosmos.implementation;

import com.azure.cosmos.CosmosException;
import org.mockito.Mockito;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import static com.azure.cosmos.implementation.TestUtils.mockDiagnosticsClientContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class SessionTokenHelperTests {
    @Test(groups = "unit")
    public void isCompoundSessionTokenRecognizesCommaAndSemicolonDelimiters() {
        assertThat(SessionTokenHelper.isCompoundSessionToken("0:1#10#1=10,1:1#20#1=20")).isTrue();
        assertThat(SessionTokenHelper.isCompoundSessionToken("0:1#10#1=10;1:1#20#1=20")).isTrue();
        assertThat(SessionTokenHelper.isCompoundSessionToken("0:1#10#1=10,1:1#20#1=20;2:1#30#1=30")).isTrue();
        assertThat(SessionTokenHelper.isCompoundSessionToken("0:1#10#1=10")).isFalse();
        assertThat(SessionTokenHelper.isCompoundSessionToken("")).isFalse();
        assertThat(SessionTokenHelper.isCompoundSessionToken(null)).isFalse();
    }

    @DataProvider
    public Object[][] explicitTokenSelections() {
        return new Object[][] {
            {"0:1#10#1=10,1:1#20#1=20", null, "1#20#1=20"},
            {"0:1#10#1=10;1:1#20#1=20", null, "1#20#1=20"},
            {"0:1#10#1=10,1:1#20#1=20;2:1#30#1=30", null, "1#20#1=20"},
            {"1:1#20#1=20", Collections.emptyList(), "1#20#1=20"},
            {"0:1#10#1=10", Collections.singletonList("0"), null},
            {"0:1#10#1=10,1:1#20#1=20", Collections.singletonList("0"), "1#20#1=20"},
            {"0:1#100#1=100,1:1#20#1=20", Collections.singletonList("0"), "1#100#1=100"},
            {"1:1#20#1=20,0:2#100#2=100", Collections.singletonList("0"), "2#100#2=100"},
            {"0:1#100#1=10#2=20,2:1#120#1=15#2=10", Arrays.asList("0", "2"), null},
            {"9:1#999#1=999,1:1#20#1=20", null, "1#20#1=20"},
            {"9:1#999#1=999,9:1#998#2=998,1:1#20#1=20", null, "1#20#1=20"},
            {"0:1#10#1=10,2:1#20#1=20", null, null}
        };
    }

    @Test(groups = "unit", dataProvider = "explicitTokenSelections")
    public void passOneRequiresExactTargetMatchAndMergesApplicableParents(
        String compoundToken, List<String> parents, String expected) {

        PartitionKeyRange target = new PartitionKeyRange("1", "", "FF", parents);
        ISessionToken selected = SessionTokenHelper.scopeCompoundSessionToken(compoundToken, target);

        if (expected == null) {
            assertThat(selected).isNull();
        } else {
            assertThat(selected).isEqualTo(SessionTokenHelper.parse(expected));
        }
    }

    @DataProvider
    public Object[][] malformedTokens() {
        return new Object[][] {
            {"malformed,1:1#20#1=20"},
            {"1:1#20#1=20,malformed"},
            {"1:not-a-vector,0:1#10#1=10"},
            {"9:not-a-vector,1:1#20#1=20"},
            {"1:1#20#1=20,9:not-a-vector"},
            {"1:1#20#1=20;9:not-a-vector"},
            {"1:1#20#1=20:extra"},
            {"1:1#20#1=20,1:1#30#1=30,9:not-a-vector"},
            {"0:1#10#1=10,1:"},
            {"1: 1#20#1=20,0:1#10#1=10"},
            {"0:1#10#1=10, "}
        };
    }

    @Test(groups = "unit", dataProvider = "malformedTokens")
    public void validatesAllSegmentsIncludingNonmatchingOnes(String token) {
        assertThatThrownBy(() -> SessionTokenHelper.scopeCompoundSessionToken(
            token, new PartitionKeyRange("1", "", "FF")))
            .isInstanceOf(BadRequestException.class)
            .isInstanceOfSatisfying(CosmosException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.BADREQUEST));
    }

    @DataProvider
    public Object[][] delimiterEdgeCases() {
        return new Object[][] {
            // Trailing, leading, and duplicate comma/semicolon delimiters are ignored (RemoveEmptyEntries semantics)
            {"1:1#20#1=20,", "1#20#1=20"},
            {",1:1#20#1=20", "1#20#1=20"},
            {"0:1#10#1=10,,1:1#20#1=20", "1#20#1=20"},
            {"1:1#20#1=20;", "1#20#1=20"},
            {";1:1#20#1=20", "1#20#1=20"},
            {"0:1#10#1=10;;1:1#20#1=20", "1#20#1=20"},
            {"0:1#10#1=10,;1:1#20#1=20", "1#20#1=20"},
            // Delimiters only yields zero segments -> unmatched (null), not an exception
            {",", null},
            {",,,", null},
            {";;;", null},
            // Whitespace before a range ID is not trimmed -> does not match range "1"
            {"0:1#10#1=10, 1:1#20#1=20", null}
        };
    }

    @Test(groups = "unit", dataProvider = "delimiterEdgeCases")
    public void delimiterEdgeCasesMatchRemoveEmptyEntriesSemantics(String token, String expected) {
        ISessionToken selected = SessionTokenHelper.scopeCompoundSessionToken(
            token, new PartitionKeyRange("1", "", "FF"));
        if (expected == null) {
            assertThat(selected).isNull();
        } else {
            assertThat(selected).isEqualTo(SessionTokenHelper.parse(expected));
        }
    }

    @DataProvider
    public Object[][] duplicateTargetProgress() {
        return new Object[][] {
            {"1:1#20#1=20,1:1#20#1=20", "1#20#1=20"},
            {"1:1#20#1=20,1:1#30#1=30", "1#30#1=30"},
            {"1:1#20#1=20;1:1#30#1=30", "1#30#1=30"},
            {"1:1#20#1=20#2=40,1:1#30#1=10#2=25", "1#30#1=20#2=40"},
            {"1:1#20#1=20,1:2#30#2=30,1:3#40#3=40", "3#40#3=40"}
        };
    }

    @Test(groups = "unit", dataProvider = "duplicateTargetProgress")
    public void mergesDuplicateExactMatches(String token, String expected) {
        assertThat(SessionTokenHelper.scopeCompoundSessionToken(
            token, new PartitionKeyRange("1", "", "FF")))
            .isEqualTo(SessionTokenHelper.parse(expected));
    }

    @Test(groups = "unit")
    public void setterAppliesExplicitProgressWithoutConsultingAmbientState() {
        RxDocumentServiceRequest request = request();
        request.requestContext.resolvedPartitionKeyRange = new PartitionKeyRange(
            "1", "", "FF", Collections.singletonList("0"));
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, "0:1#10#1=10,9:1#999#1=999");
        ISessionContainer ambient = Mockito.mock(ISessionContainer.class);

        SessionTokenHelper.setPartitionLocalSessionToken(request, ambient);

        assertThat(request.requestContext.sessionToken).isEqualTo(SessionTokenHelper.parse("1#10#1=10"));
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo("1:1#10#1=10");
        Mockito.verifyNoInteractions(ambient);
    }

    @Test(groups = "unit")
    public void compoundScopingDoesNotInheritParentProgress() {
        PartitionKeyRange target = new PartitionKeyRange("1", "", "FF", Collections.singletonList("0"));

        assertThat(SessionTokenHelper.scopeCompoundSessionToken(
            "0:1#10#1=10,2:1#999#1=999", target)).isNull();
        assertThat(SessionTokenHelper.scopeCompoundSessionToken(
            "0:1#10#1=10,2:1#999#1=999", target, false)).isNull();
    }

    @DataProvider
    public Object[][] parentFallbackSelections() {
        return new Object[][] {
            // Single-parent split fallback (comma and semicolon)
            {"0:1#10#1=10,2:1#999#1=999", Collections.singletonList("0"), "1#10#1=10"},
            {"0:1#10#1=10;2:1#999#1=999", Collections.singletonList("0"), "1#10#1=10"},
            // Multi-parent merge fallback
            {"0:1#100#1=10#2=20,2:1#120#1=15#2=10", Arrays.asList("0", "2"), "1#120#1=15#2=20"},
            // Child + higher parent progress merged
            {"0:1#100#1=100,1:1#20#1=20", Collections.singletonList("0"), "1#100#1=100"},
            // Child + parent differing versions merged
            {"1:1#20#1=20,0:2#100#2=100", Collections.singletonList("0"), "2#100#2=100"},
            // Duplicate exact target + parent merged
            {"1:1#20#1=20,1:1#30#1=30,0:1#10#1=10", Collections.singletonList("0"), "1#30#1=30"},
            // Duplicate parent IDs merged
            {"0:1#10#1=10,0:1#20#1=20", Collections.singletonList("0"), "1#20#1=20"},
            {"0:1#10#1=10,0:1#20#1=20,2:1#30#1=30", Arrays.asList("0", "2"), "1#30#1=30"},
            // No matching target or parent
            {"9:1#10#1=10,8:1#20#1=20", Collections.singletonList("0"), null},
            {"0:1#10#1=10,2:1#20#1=20", null, null}
        };
    }

    @Test(groups = "unit", dataProvider = "parentFallbackSelections")
    public void compoundScopingWithParentFallbackSelectsExpectedProgress(
        String compoundToken, List<String> parents, String expected) {

        PartitionKeyRange target = new PartitionKeyRange("1", "", "FF", parents);
        ISessionToken selected = SessionTokenHelper.scopeCompoundSessionToken(compoundToken, target, true);

        if (expected == null) {
            assertThat(selected).isNull();
        } else {
            assertThat(selected).isEqualTo(SessionTokenHelper.parse(expected));
        }
    }

    @Test(groups = "unit", dataProvider = "malformedTokens")
    public void parentFallbackStillValidatesAllSegments(String token) {
        PartitionKeyRange target = new PartitionKeyRange("1", "", "FF", Collections.singletonList("0"));
        assertThatThrownBy(() -> SessionTokenHelper.scopeCompoundSessionToken(token, target, true))
            .isInstanceOf(BadRequestException.class)
            .isInstanceOfSatisfying(CosmosException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.BADREQUEST));
    }

    @Test(groups = "unit")
    public void compoundScopingValidatesTokensEvenWithoutATarget() {
        assertThat(SessionTokenHelper.scopeCompoundSessionToken(
            "0:1#10#1=10,1:1#20#1=20", null)).isNull();
        assertThatThrownBy(() -> SessionTokenHelper.scopeCompoundSessionToken(
            "0:1#10#1=10,invalid", null)).isInstanceOf(BadRequestException.class);
    }

    @Test(groups = "unit")
    public void recordUnmatchedSessionTokenRecordsShortTokenVerbatim() {
        RxDocumentServiceRequest request = request();
        request.requestContext.resolvedCollectionRid = "rid";
        String shortToken = "0:1#10#1=10,2:1#20#1=20";

        SessionTokenHelper.recordUnmatchedSessionToken(request, shortToken, "1");

        assertThat(request.requestContext.getSessionTokenEvaluationResults()).hasSize(1)
            .allSatisfy(result -> {
                assertThat(result).contains(shortToken, "pkRangeId : 1", "collectionRid : rid", "could not be evaluated");
                assertThat(result).doesNotContain("truncated");
            });
    }

    @Test(groups = "unit")
    public void recordUnmatchedSessionTokenTruncatesOversizedTokenInDiagnostics() {
        RxDocumentServiceRequest request = request();
        request.requestContext.resolvedCollectionRid = "rid";
        StringBuilder sb = new StringBuilder(2048);
        for (int i = 0; sb.length() < 2000; i++) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(i).append(":1#100#1=100#2=100");
        }
        String oversizedToken = sb.toString();

        SessionTokenHelper.recordUnmatchedSessionToken(request, oversizedToken, "1");

        assertThat(request.requestContext.getSessionTokenEvaluationResults()).hasSize(1)
            .allSatisfy(result -> {
                assertThat(result).contains(
                    "could not be evaluated",
                    "pkRangeId : 1",
                    "collectionRid : rid",
                    "truncated, length=" + oversizedToken.length());
                assertThat(result).doesNotContain(oversizedToken);
                assertThat(result.length()).isLessThan(1024);
            });
    }

    @Test(groups = "unit")
    public void setterRecordsNoMatchAndClearsProgressWithoutAmbientSubstitution() {
        RxDocumentServiceRequest request = request();
        request.requestContext.resolvedCollectionRid = "rid";
        request.requestContext.sessionToken = SessionTokenHelper.parse("1#999#1=999");
        String explicitToken = "0:1#10#1=10,2:1#20#1=20";
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, explicitToken);
        ISessionContainer ambient = Mockito.mock(ISessionContainer.class);

        SessionTokenHelper.setPartitionLocalSessionToken(request, "1", ambient);

        assertThat(request.requestContext.sessionToken).isNull();
        assertThat(request.getHeaders()).doesNotContainKey(HttpConstants.HttpHeaders.SESSION_TOKEN);
        assertThat(request.requestContext.getSessionTokenEvaluationResults()).hasSize(1)
            .allSatisfy(result -> assertThat(result).contains(explicitToken, "pkRangeId : 1", "collectionRid : rid"));
        Mockito.verifyNoInteractions(ambient);
    }

    @DataProvider
    public Object[][] absentTokens() {
        return new Object[][] {{null}, {""}};
    }

    @Test(groups = "unit", dataProvider = "absentTokens")
    public void setterUsesAmbientProgressOnlyWhenExplicitTokenIsAbsent(String explicitToken) {
        RxDocumentServiceRequest request = request();
        if (explicitToken != null) {
            request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, explicitToken);
        }
        ISessionContainer ambient = Mockito.mock(ISessionContainer.class);
        ISessionToken progress = SessionTokenHelper.parse("1#30#1=30");
        Mockito.when(ambient.resolvePartitionLocalSessionToken(request, "1")).thenReturn(progress);

        SessionTokenHelper.setPartitionLocalSessionToken(request, "1", ambient);

        assertThat(request.requestContext.sessionToken).isSameAs(progress);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo("1:1#30#1=30");
        Mockito.verify(ambient).resolvePartitionLocalSessionToken(request, "1");
        Mockito.verifyNoMoreInteractions(ambient);
    }

    @Test(groups = "unit")
    public void setterClearsPreviousProgressWhenAmbientHasNoToken() {
        RxDocumentServiceRequest request = request();
        request.requestContext.sessionToken = SessionTokenHelper.parse("1#30#1=30");
        ISessionContainer ambient = Mockito.mock(ISessionContainer.class);

        SessionTokenHelper.setPartitionLocalSessionToken(request, "1", ambient);

        assertThat(request.requestContext.sessionToken).isNull();
        assertThat(request.getHeaders()).doesNotContainKey(HttpConstants.HttpHeaders.SESSION_TOKEN);
    }

    @Test(groups = "unit")
    public void setterDoesNotMutateProgressOnSelectionFailure() {
        RxDocumentServiceRequest request = request();
        ISessionToken previous = SessionTokenHelper.parse("1#30#1=30");
        request.requestContext.sessionToken = previous;
        String invalidToken = "1:1#20#1=20,9:not-a-vector";
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, invalidToken);
        ISessionContainer ambient = Mockito.mock(ISessionContainer.class);

        assertThatThrownBy(() -> SessionTokenHelper.setPartitionLocalSessionToken(request, "1", ambient))
            .isInstanceOf(RuntimeException.class);

        assertThat(request.requestContext.sessionToken).isSameAs(previous);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo(invalidToken);
        Mockito.verifyNoInteractions(ambient);
    }

    @Test(groups = "unit")
    public void validateAndRemoveStillValidatesBeforeRemovingTheHeader() {
        RxDocumentServiceRequest request = request();
        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, "1:1#20#1=20,2:1#30#1=30");
        SessionTokenHelper.validateAndRemoveSessionToken(request);
        assertThat(request.getHeaders()).doesNotContainKey(HttpConstants.HttpHeaders.SESSION_TOKEN);

        request.getHeaders().put(HttpConstants.HttpHeaders.SESSION_TOKEN, "invalid");
        assertThatThrownBy(() -> SessionTokenHelper.validateAndRemoveSessionToken(request))
            .isInstanceOf(BadRequestException.class);
        assertThat(request.getHeaders().get(HttpConstants.HttpHeaders.SESSION_TOKEN)).isEqualTo("invalid");
    }

    @Test(groups = "unit")
    public void missingPartitionKeyRangeIdInContext() {
        try {
            ISessionContainer mockedSessionContainer = Mockito.mock(ISessionContainer.class);

            RxDocumentServiceRequest req =
                RxDocumentServiceRequest.create(mockDiagnosticsClientContext(), OperationType.Read, ResourceType.Document,
                    "/docs/",
                    new Database(),
                    new HashMap<>());

            SessionTokenHelper.setPartitionLocalSessionToken(req, null, mockedSessionContainer);
            Assert.fail("It should fail with internalServerError due to missing pkRangeId");
        } catch (CosmosException cosmosException) {
            assertThat(cosmosException.getStatusCode()).isEqualTo(HttpConstants.StatusCodes.INTERNAL_SERVER_ERROR);
            assertThat(cosmosException.getSubStatusCode()).isEqualTo(HttpConstants.SubStatusCodes.MISSING_PARTITION_KEY_RANGE_ID_IN_CONTEXT);
            assertThat(cosmosException.getMessage()).contains(RMResources.PartitionKeyRangeIdAbsentInContext);
        }
    }

    private static RxDocumentServiceRequest request() {
        return RxDocumentServiceRequest.createFromName(mockDiagnosticsClientContext(), OperationType.Read,
            "dbs/db/colls/coll/docs/item", ResourceType.Document);
    }

}
