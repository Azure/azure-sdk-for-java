@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = 'eastus'

@description('The AAD Client ID of the test application service principal.')
param testApplicationOid string
param blobStorageAccount string = 'azuresdktrainingdatatme'
param trainingDataContainerV3 string = 'trainingdata-v3'
param selectionMarkTrainingDataContainerV3 string = 'selectionmark-v3'
param trainingDataContainer string = 'trainingdata'
param selectionMarkTrainingDataContainer string = 'selectionmark'
param errorTrainingDataContainer string = 'trainingdata-error'
param blobResourceId string = resourceId(
  '4d042dc6-fe17-4698-a23f-ec6a8d1e98f4',
  'static-test-resources',
  'Microsoft.Storage/storageAccounts',
  blobStorageAccount
)
param trainingDataSasPropertiesV3 object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${trainingDataContainerV3}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param selectionMarkTrainingDataSasPropertiesV3 object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${selectionMarkTrainingDataContainerV3}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param trainingDataSasProperties object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${trainingDataContainer}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param selectionMarkTrainingDataSasProperties object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${selectionMarkTrainingDataContainer}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param errorTrainingDataSasProperties object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${errorTrainingDataContainer}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param testingDataContainer string = 'testingdata'
param testingDataSasProperties object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${testingDataContainer}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param multiPageTestingDataContainerV3 string = 'multipage-training-data-v3'
param multiPageTestingDataSasPropertiesV3 object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${multiPageTestingDataContainerV3}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param multiPageTestingDataContainer string = 'multipage-training-data'
param multiPageTestingDataSasProperties object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${multiPageTestingDataContainer}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'P2M')
  signedPermission: 'rl'
  signedResource: 'c'
}
param classifierTrainingDataContainer string = 'training-data-classifier'
param classifierTrainingSasProperties object = {
  canonicalizedResource: '/blob/${blobStorageAccount}/${classifierTrainingDataContainer}'
  signedExpiry: dateTimeAdd(utcNow('u'), 'PT3H')
  signedPermission: 'rl'
  signedResource: 'c'
}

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

output AZURE_FORM_RECOGNIZER_ENDPOINT string = 'https://${baseName}${cognitiveServicesEndpointSuffix}/'
output FORM_RECOGNIZER_TRAINING_BLOB_CONTAINER_SAS_URL string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${trainingDataContainer}?${listServiceSas(blobResourceId,'2019-06-01',trainingDataSasProperties).serviceSasToken}'
output FORM_RECOGNIZER_ERROR_TRAINING_BLOB_CONTAINER_SAS_URL string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${errorTrainingDataContainer}?${listServiceSas(blobResourceId,'2019-06-01',errorTrainingDataSasProperties).serviceSasToken}'
output FORM_RECOGNIZER_TESTING_BLOB_CONTAINER_SAS_URL string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${testingDataContainer}?${listServiceSas(blobResourceId,'2019-06-01',testingDataSasProperties).serviceSasToken}'
output FORM_RECOGNIZER_MULTIPAGE_TRAINING_BLOB_CONTAINER_SAS_URL string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${multiPageTestingDataContainer}?${listServiceSas(blobResourceId,'2019-06-01',multiPageTestingDataSasProperties).serviceSasToken}'
output FORM_RECOGNIZER_SELECTION_MARK_BLOB_CONTAINER_SAS_URL string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${selectionMarkTrainingDataContainer}?${listServiceSas(blobResourceId,'2019-06-01',selectionMarkTrainingDataSasProperties).serviceSasToken}'
output FORM_RECOGNIZER_CLASSIFIER_TRAINING_BLOB_CONTAINER_SAS_URL string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${classifierTrainingDataContainer}?${listServiceSas(blobResourceId,'2019-06-01',classifierTrainingSasProperties).serviceSasToken}'
output FORM_RECOGNIZER_TARGET_RESOURCE_REGION string = location
output FORM_RECOGNIZER_TARGET_RESOURCE_ID string = base.id
output FORM_RECOGNIZER_TRAINING_BLOB_CONTAINER_SAS_URL_V3 string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${trainingDataContainerV3}?${listServiceSas(blobResourceId,'2019-06-01',trainingDataSasPropertiesV3).serviceSasToken}'
output FORM_RECOGNIZER_MULTIPAGE_TRAINING_BLOB_CONTAINER_SAS_URL_V3 string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${multiPageTestingDataContainerV3}?${listServiceSas(blobResourceId,'2019-06-01',multiPageTestingDataSasPropertiesV3).serviceSasToken}'
output FORM_RECOGNIZER_SELECTION_MARK_BLOB_CONTAINER_SAS_URL_V3 string = '${reference(blobResourceId,'2019-06-01').primaryEndpoints.blob}${selectionMarkTrainingDataContainerV3}?${listServiceSas(blobResourceId,'2019-06-01',selectionMarkTrainingDataSasPropertiesV3).serviceSasToken}'
