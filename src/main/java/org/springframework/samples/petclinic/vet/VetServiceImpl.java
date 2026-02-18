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
package org.springframework.samples.petclinic.vet;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class VetServiceImpl implements VetServiceReactive {

	private final VeterinarianRepository veterinarianRepo;

	private final VetSpecialtiesRepository veterinarianSpecializationRepo;

	private final SpecialtyRepo specializationRepo;

	public VetServiceImpl(VeterinarianRepository veterinarianRepo,
			VetSpecialtiesRepository veterinarianSpecializationRepo, SpecialtyRepo specializationRepo) {
		this.veterinarianRepo = veterinarianRepo;
		this.veterinarianSpecializationRepo = veterinarianSpecializationRepo;
		this.specializationRepo = specializationRepo;
	}

	@Override
	public Mono<Vets> getVetsAsListReactive() {
		return veterinarianRepo.findAll()
			.flatMap(this::loadSpecialtiesForVet)
			.collectList()
			.map(veterinarianCollection -> {
				Vets veterinarianGroup = new Vets();
				veterinarianGroup.getVetList().addAll(veterinarianCollection);
				return veterinarianGroup;
			});
	}

	@Override
	public Flux<Vet> findAllPaginated(Pageable pageRequest) {
		return veterinarianRepo.findAllBy(pageRequest).flatMap(this::loadSpecialtiesForVet);
	}

	private Mono<Vet> loadSpecialtiesForVet(Vet veterinarian) {
		if (!veterinarian.getSpecialties().isEmpty())
			return Mono.just(veterinarian);

		Mono<Map<Integer, Specialty>> specializationByIdMono = specializationRepo.findAll()
			.collectMap(Specialty::getId);

		return veterinarianSpecializationRepo.findAllByVetId(veterinarian.getId())
			.collectList()
			.zipWith(specializationByIdMono)
			.map(pair -> {
				List<VetSpecialty> veterinarianSpecializations = pair.getT1();
				Map<Integer, Specialty> specializationById = pair.getT2();

				// Add all specialties to the vet
				for (VetSpecialty veterinarianSpecialization : veterinarianSpecializations) {
					Specialty specialization = specializationById.get(veterinarianSpecialization.getSpecialtyId());
					if (specialization != null) {
						veterinarian.addToSpecialties(specialization);
					}
				}

				return veterinarian;
			});
	}

}
