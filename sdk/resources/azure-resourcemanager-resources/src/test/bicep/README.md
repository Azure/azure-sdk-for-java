# ARM test fixtures

From this directory, regenerate the JSON fixtures with [Bicep CLI v0.50.24](https://github.com/Azure/bicep/releases/tag/v0.50.24):

```shell
bicep build deployTemplateWithError.bicep --outfile ../resources/deployTemplateWithError.json
bicep build vnetTwoSubnetsTemplate.bicep --outfile ../resources/vnetTwoSubnetsTemplate.json
```

Commit the Bicep sources and generated JSON together. Java tests load the JSON from the test classpath and do not require the Bicep CLI.

`deployTemplateWithError.bicep` intentionally deploys the second subnet as a separate child resource with a prefix outside the VNet address space. `DeploymentsTests` checks that the failure is attributed to that subnet; do not make the prefix valid or inline that subnet into the VNet.
