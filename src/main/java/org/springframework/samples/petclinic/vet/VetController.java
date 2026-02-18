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

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * @author Juergen Hoeller
 * @author Mark Fisher
 * @author Ken Krebs
 * @author Arjen Poutsma
 */
@Controller
class VetController {

	private static final int DEFAULT_PAGE_SIZE = 5;

	private final VetServiceReactive veterinarianService;

	public VetController(VetServiceReactive veterinarianService) {
		this.veterinarianService = veterinarianService;
	}

	@GetMapping("/vets.html")
	public Mono<String> showVetList(@RequestParam(defaultValue = "1") int pageIndex, Model paginationModel) {
		// Here we are returning an object of type 'Vets' rather than a collection of Vet
		// objects so it is simpler for Object-Xml mapping
		Flux<Vet> vetsFlux = findAllPaginatedReactive(pageIndex);
		return vetsFlux.collectList().map(vetsList -> populatePaginationModel(pageIndex, vetsList, paginationModel));
	}

	private String populatePaginationModel(int pageIndex, List<Vet> vetsList, Model paginationModel) {
		paginationModel.addAttribute("currentPage", pageIndex);
		// model.addAttribute("totalPages", paginated.getTotalPages());
		// model.addAttribute("totalItems", paginated.getTotalElements());
		paginationModel.addAttribute("listVets", vetsList);
		return "vets/vetList";
	}

	private Flux<Vet> findAllPaginatedReactive(int pageIndex) {
		Pageable pageRequest = PageRequest.of(pageIndex - 1, DEFAULT_PAGE_SIZE);
		return veterinarianService.findAllPaginated(pageRequest);
	}

	@GetMapping({ "/vets" })
	@ResponseBody
	public Mono<Vets> showResourcesVetList() {
		// Here we are returning an object of type 'Vets' rather than a collection of Vet
		// objects so it is simpler for JSon/Object mapping
		return veterinarianService.getVetsAsListReactive();
	}

}
