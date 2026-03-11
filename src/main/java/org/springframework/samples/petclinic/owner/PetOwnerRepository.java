/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.owner;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Repository class for <code>Pet</code> domain objects. All method names are compliant
 * with Spring Data naming conventions so this interface can easily be extended for Spring
 * Data. See:
 * https://docs.spring.io/spring-data/r2dbc/docs/current/reference/html/#repositories
 */
public interface PetOwnerRepository extends R2dbcRepository<Pet, Integer> {

	/**
	 * Find all pets for an owner.
	 * @param ownerId the owner id
	 * @return a Flux of Pet objects
	 */
	Flux<Pet> findByOwnerId(Integer ownerId);

	Mono<Pet> findByIdAndOwnerId(Integer id, Integer ownerId);

}
