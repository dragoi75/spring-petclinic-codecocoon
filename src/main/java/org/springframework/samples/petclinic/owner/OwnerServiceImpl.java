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
public class OwnerServiceImpl implements OwnerReactiveService {

	private final OwnerSearchRepository ownerRepository;

	private final PetRepository petService;

	public OwnerServiceImpl(OwnerSearchRepository ownerRepository, PetRepository petService) {
		this.ownerRepository = ownerRepository;
		this.petService = petService;
	}

	@Override
	public Flux<Owner> findByLastNameStartingWith(@Nullable String lastName, Pageable pageable) {
		return ownerRepository.findByLastNameStartingWith(lastName == null ? "" : lastName, pageable)
			.flatMap(this::loadOwnerWithPets);
	}

	@Override
	@Transactional
	public Mono<Owner> saveOwner(Owner owner) {
		return ownerRepository.save(owner);
	}

	@Override
	public Mono<Owner> findReactiveById(Integer id) {
		return ownerRepository.findById(id).flatMap(this::loadOwnerWithPets);
	}

	private Flux<Pet> findPetsByOwnerId(Integer ownerId) {
		return petService.findAllByOwnerId(ownerId);
	}

	private Mono<Owner> loadOwnerWithPets(Owner owner) {
		return findPetsByOwnerId(owner.getId()).doOnNext(owner::addNewPet).then(Mono.just(owner));
	}

}
