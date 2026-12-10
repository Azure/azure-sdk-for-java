# Client Core Linting Extensions shared library for Java

Linting Extensions is a shared library for Java that provides extensions to Checkstyle, Spotbugs, and RevApi to help
enforce the SDK for Java guidelines.

## Getting started

### Prerequisites

* [Java Development Kit (JDK)](https://learn.microsoft.com/azure/developer/java/fundamentals/java-jdk-install) with version 8 or above.

Until `linting-extensions` 1.0.0-beta.3 is published, install it from this checkout before running Checkstyle or RevApi
on a standalone SDK module:

```sh
mvn -f sdk/tools/linting-extensions/pom.xml install
```

Use the same Maven local repository for both commands. Root reactor builds can build the extension from source.

## Key concepts

### Consolidated Checkstyle rules

`PublicApiTypeCheck` checks public API signatures for implementation-package types and unapproved external
dependencies. Configure `allowedDependencyPrefixes` with the package prefixes allowed by the SDK. The `java.` and
`javax.` prefixes are always allowed. `checkImplementationTypes` and `checkExternalDependencies` both default to `true`.

`ExceptionHandlingCheck` validates exception logging, checks that exceptions created through throwable logging events
are not discarded, and checks that throws in catch blocks preserve the caught cause. Set `loggingApi` to `azure-core` for Track2
logging or `clientcore` for ClientCore and VNext logging; the default is `clientcore`. The Azure Core policy preserves
its restriction to instance methods in non-static classes. The ClientCore policy preserves its immediate-validation
exception exemptions. `checkThrownExceptions`, `checkDiscardedExceptions`, and `checkCaughtExceptionCause` default to
`true`; the discarded-exception policy only applies to ClientCore logging.

The repository configurations register each consolidated rule once. The previous rule classes have been removed;
configure `PublicApiTypeCheck` and `ExceptionHandlingCheck` directly. Diagnostics identify the consolidated check as
their source:

| Removed checks | Replacement rule |
| --- | --- |
| `NoImplInPublicAPI`, `ExternalDependencyExposedCheck` | `PublicApiTypeCheck` |
| `ExceptionCreatedButNotThrownCheck`, `ThrowFromClientLoggerCheck`, `RawExceptionThrowCheck`, `UseCaughtExceptionCauseCheck` | `ExceptionHandlingCheck` |

Replace the old names in suppression `checks` selectors with the fully qualified replacement rule name, such as
`io.clientcore.linting.extensions.checkstyle.checks.PublicApiTypeCheck`. Pair the `checks` selector with a `message`
pattern to suppress only the intended policy. The suppression generator groups diagnostics from the consolidated
checks by policy using the reported messages.

Production SDK checks skip test and sample source files before performing their analysis when their diagnostics
would be suppressed by `SdkCheckFilter`. `StepVerifierCheck` remains active in test and shared-test source files.
The obsolete `JavadocInlineTagCheck` and `JavadocCodeSnippetCheck` have been removed.

## Examples

## Troubleshooting

## Next steps

## Contributing
This project welcomes contributions and suggestions. Most contributions require
you to agree to a Contributor License Agreement (CLA) declaring that you have
the right to, and actually do, grant us the rights to use your contribution.
For details, visit https://cla.microsoft.com.

When you submit a pull request, a CLA-bot will automatically determine whether
you need to provide a CLA and decorate the PR appropriately (e.g., label,
comment). Simply follow the instructions provided by the bot. You will only
need to do this once across all repos using our CLA.

This project has adopted the
[Microsoft Open Source Code of Conduct](https://opensource.microsoft.com/codeofconduct). For more information,
see the Code of Conduct FAQ or contact opencode@microsoft.com with any
additional questions or comments.

<!-- LINKS -->
