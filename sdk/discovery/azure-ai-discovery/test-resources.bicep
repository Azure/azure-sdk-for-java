@description('The base resource name.')
param baseName string = resourceGroup().name

@description('The client OID to grant access to test resources.')
param testApplicationOid string = ''

@description('The tenant ID to which the application and resources belong.')
param tenantId string = ''

@description('The location of the resource. By default, this is the same as the resource group.')
param location string = resourceGroup().location

@description('Endpoint of a pre-provisioned Discovery Workspace service. Supplied at test time; not deployed by this template.')
param workspaceEndpoint string = 'https://test-wkspc.workspace.discovery.azure.com'

@description('Endpoint of a pre-provisioned Discovery Bookshelf service. Supplied at test time; not deployed by this template.')
param bookshelfEndpoint string = 'https://test-bkshlf.bookshelf.discovery.azure.com'

@description('Name of a pre-provisioned Discovery project used by Workspace tests.')
param projectName string = 'test-project'

@description('Name of a pre-provisioned investigation used by Workspace tests.')
param investigationName string = 'test-invst'

@description('Name of a pre-provisioned agent used by Workspace tests.')
param agentName string = 'test-agent'

@description('Name of a pre-provisioned knowledge base used by Bookshelf tests.')
param knowledgeBaseName string = 'test-kb'

@description('Resource ID of a pre-provisioned Discovery tool used by Tools tests.')
param toolId string = '/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/test-rg/providers/Microsoft.Discovery/tools/testtool'

@description('Resource ID of a pre-provisioned node pool used by Tools tests.')
param nodePoolId string = '/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/test-rg/providers/Microsoft.Discovery/supercomputers/test-sc/nodePools/nodepool1'

@description('Resource ID of a pre-provisioned storage asset used by Bookshelf tests.')
param storageAssetId string = '/subscriptions/00000000-0000-0000-0000-000000000000/resourcegroups/test-rg/providers/microsoft.discovery/storagecontainers/test-storage/storageassets/test-sa'

@description('Resource ID of a user-assigned managed identity used by Bookshelf tests.')
param userAssignedIdentity string = '/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/test-rg/providers/Microsoft.ManagedIdentity/userAssignedIdentities/test-mi'

output AZURE_DISCOVERY_WORKSPACE_ENDPOINT string = workspaceEndpoint
output AZURE_DISCOVERY_BOOKSHELF_ENDPOINT string = bookshelfEndpoint
output AZURE_DISCOVERY_PROJECT_NAME string = projectName
output AZURE_DISCOVERY_INVESTIGATION_NAME string = investigationName
output AGENT_NAME string = agentName
output KNOWLEDGE_BASE_NAME string = knowledgeBaseName
output TOOL_ID string = toolId
output NODE_POOL_ID string = nodePoolId
output STORAGE_ASSET_ID string = storageAssetId
output USER_ASSIGNED_IDENTITY string = userAssignedIdentity
