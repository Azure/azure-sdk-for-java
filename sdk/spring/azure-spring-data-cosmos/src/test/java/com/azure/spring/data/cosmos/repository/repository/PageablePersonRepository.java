// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.spring.data.cosmos.repository.repository;

import com.azure.spring.data.cosmos.domain.PageablePerson;
import com.azure.spring.data.cosmos.repository.CosmosRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "test.on.emulator", havingValue = "false", matchIfMissing = true)
public interface PageablePersonRepository extends CosmosRepository<PageablePerson, String> {
}
