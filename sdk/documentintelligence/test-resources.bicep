@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = 'eastus'

@description('The AAD Client ID of the test application service principal.')
param testApplicationOid string
param blobStorageAccount string = 'azuresdktrainingdatatme'
param trainingDataContainer string = 'trainingdata-v3'
param batchTrainingDataContainer string = 'trainingdata-batch'
param batchTrainingDataResultContainer string = 'trainingdata-batch-result'
param selectionMarkTrainingDataContainer string = 'selectionmark-v3'
param multiPageTestingDataContainer string = 'multipage-training-data-v3'
param classifierTrainingDataContainer string = 'training-data-classifier'

@description('Endpoint suffix for the Cognitive Services resource. Defaults to \'.cognitiveservices.azure.com\'')
param cognitiveServicesEndpointSuffix string = '.cognitiveservices.azure.com'

resource base 'Microsoft.CognitiveServices/accounts@2023-10-01-preview' = {
  name: baseName
  sku: {
    name: 'S0'
  }
  kind: 'FormRecognizer'
  location: location
  properties: {
    customSubDomainName: baseName
  }
}

output DOCUMENTINTELLIGENCE_ENDPOINT string = 'https://${baseName}${cognitiveServicesEndpointSuffix}/'
output STORAGE_ACCOUNT_NAME string = blobStorageAccount
output TRAINING_DATA_CONTAINER_NAME string = trainingDataContainer
output SELECTION_MARK_DATA_CONTAINER_NAME string = selectionMarkTrainingDataContainer
output CLASSIFIER_TRAINING_DATA_CONTAINER_NAME string = classifierTrainingDataContainer
output BATCH_TRAINING_DATA_CONTAINER_NAME string = batchTrainingDataContainer
output BATCH_TRAINING_DATA_RESULT_CONTAINER_NAME string = batchTrainingDataResultContainer
output MULTIPAGE_TRAINING_DATA_CONTAINER_NAME string = multiPageTestingDataContainer
