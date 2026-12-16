# ARM test fixture

From this directory, regenerate the JSON fixture with [Bicep CLI v0.50.24](https://github.com/Azure/bicep/releases/tag/v0.50.24):

```shell
bicep build deploymentTemplate.bicep --outfile ../resources/deploymentTemplate.json
```

Commit the Bicep source and generated JSON together. `MethodsWithContextTests` loads the JSON from the test classpath and does not require the Bicep CLI.
