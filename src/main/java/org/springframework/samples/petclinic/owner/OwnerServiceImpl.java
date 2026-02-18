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

	private final OwnerDao ownerRepository;

	private final PetManager petService;

	public OwnerServiceImpl(OwnerDao ownerRepository, PetManager petService) {
		this.ownerRepository = ownerRepository;
		this.petService = petService;
	}

	@Override
	public Flux<Owner> findByLastNameStartsWithReactive(@Nullable String lastName, Pageable pageable) {
		return ownerRepository.findByLastNameStartingWith(lastName == null ? "" : lastName, pageable)
			.flatMap(this::loadOwner);
	}

	@Override
	@Transactional
	public Mono<Owner> saveOwner(Owner owner) {
		return ownerRepository.save(owner);
	}

	@Override
	public Mono<Owner> findReactiveById(Integer id) {
		return ownerRepository.findById(id).flatMap(this::loadOwner);
	}

	private Flux<Pet> findPetsByOwnerIdAsync(Integer ownerId) {
		return petService.findPetsByOwnerId(ownerId);
	}

	private Mono<Owner> loadOwner(Owner owner) {
		return findPetsByOwnerIdAsync(owner.getId()).doOnNext(owner::addToPets).then(Mono.just(owner));
	}

}
