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

import jakarta.annotation.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@Transactional(readOnly = true)
public class OwnerServiceImpl implements ReactiveOwnerService {

	private final OwnerDao ownerDao;

	private final PetManager petManager;

	public OwnerServiceImpl(OwnerDao ownerDao, PetManager petManager) {
		this.ownerDao = ownerDao;
		this.petManager = petManager;
	}

	@Override
	public Flux<Owner> findByLastNameStartsWithReactive(@Nullable String surnamePrefix, Pageable pageRequest) {
		return ownerDao.findByLastNameStartingWith(surnamePrefix == null ? "" : surnamePrefix, pageRequest)
			.flatMap(this::loadOwner);
	}

	@Override
	@Transactional
	public Mono<Owner> saveOwner(Owner subject) {
		return ownerDao.save(subject);
	}

	@Override
	public Mono<Owner> findReactiveById(Integer identifier) {
		return ownerDao.findById(identifier).flatMap(this::loadOwner);
	}

	private Flux<Pet> findPetsByOwnerIdAsync(Integer ownerIdentifier) {
		return petManager.findPetsByOwnerId(ownerIdentifier);
	}

	private Mono<Owner> loadOwner(Owner subject) {
		return findPetsByOwnerIdAsync(subject.getId()).doOnNext(subject::addToPets).then(Mono.just(subject));
	}

}
