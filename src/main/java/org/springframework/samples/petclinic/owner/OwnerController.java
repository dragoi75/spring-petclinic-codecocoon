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

import java.util.List;

import jakarta.annotation.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ServerWebExchange;

import jakarta.validation.Valid;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Wick Dynex
 */
@Controller
class OwnerController {

	private static final String OWNER_FORM_VIEW = "owners/createOrUpdateOwnerForm";

	private static final int DEFAULT_PAGE_SIZE = 5;

	private final ReactiveOwnerService ownerManager;

	public OwnerController(ReactiveOwnerService ownerManager) {
		this.ownerManager = ownerManager;
	}

	@InitBinder
	public void setAllowedFields(WebDataBinder webDataBinder) {
		webDataBinder.setDisallowedFields("id");
	}

	@ModelAttribute("owner")
	public Mono<Owner> findOwner(@PathVariable(name = "ownerId", required = false) Integer id) {
		if (id == null) {
			return Mono.just(new Owner());
		}

		return ownerManager.findReactiveById(id);
	}

	@GetMapping("/owners/new")
	public Mono<String> initCreationForm() {
		return Mono.just(OWNER_FORM_VIEW);
	}

	@PostMapping("/owners/new")
	public Mono<String> processCreationForm(@Valid Owner proprietor, BindingResult bindingErrors,
			ServerWebExchange webExchange) {
		if (bindingErrors.hasErrors()) {
			return webExchange.getSession()
				.doOnNext(webSession -> webSession.getAttributes()
					.put("error", "There was an error in creating the owner."))
				.then(Mono.just(OWNER_FORM_VIEW));
		}

		return ownerManager.saveOwner(proprietor)
			.flatMap(persistedProprietor -> webExchange.getSession()
				.doOnNext(webSession -> webSession.getAttributes().put("message", "New Owner Created"))
				.then(Mono.just("redirect:/owners/" + persistedProprietor.getId())));
	}

	@GetMapping("/owners/find")
	public Mono<String> initFindForm() {
		return Mono.just("owners/findOwners");
	}

	@GetMapping("/owners")
	public Mono<String> processFindForm(@RequestParam(defaultValue = "1") int pageNumber, Owner proprietor,
			BindingResult bindingErrors, Model viewModel) {
		Mono<List<Owner>> ownerListMono = findPaginatedOwnersByLastNameStartingWithReactive(pageNumber,
				proprietor.getLastName())
			.collectList();

		return ownerListMono.map(searchResults -> {
			if (searchResults.isEmpty()) {
				bindingErrors.rejectValue("lastName", "notFound", "not found");
				return "owners/findOwners";
			}

			if (searchResults.size() == 1) {
				Owner locatedProprietor = searchResults.get(0);
				return "redirect:/owners/" + locatedProprietor.getId();
			}

			return populatePaginationModel(pageNumber, viewModel, searchResults);
		});
	}

	private String populatePaginationModel(int pageNumber, Model viewModel, List<Owner> ownerList) {
		viewModel.addAttribute("currentPage", pageNumber);
		// model.addAttribute("totalPages", paginated.getTotalPages());
		// model.addAttribute("totalItems", paginated.getTotalElements());
		viewModel.addAttribute("listOwners", ownerList);
		return "owners/ownersList";
	}

	private Flux<Owner> findPaginatedOwnersByLastNameStartingWithReactive(int pageNumber,
			@Nullable String lastNamePrefix) {
		Pageable pagingRequest = PageRequest.of(pageNumber - 1, DEFAULT_PAGE_SIZE);
		return ownerManager.findByLastNameStartsWithReactive(lastNamePrefix, pagingRequest);
	}

	@GetMapping("/owners/{ownerId}/edit")
	public Mono<String> initUpdateOwnerForm() {
		return Mono.just(OWNER_FORM_VIEW);
	}

	@PostMapping("/owners/{ownerId}/edit")
	public Mono<String> processUpdateOwnerForm(@Valid Owner proprietor, BindingResult bindingErrors,
			@PathVariable("ownerId") int id, ServerWebExchange webExchange) {
		if (bindingErrors.hasErrors()) {
			return webExchange.getSession()
				.doOnNext(webSession -> webSession.getAttributes()
					.put("error", "There was an error in updating the owner."))
				.then(Mono.just(OWNER_FORM_VIEW));
		}

		if (proprietor.getId() != id) {
			bindingErrors.rejectValue("id", "mismatch", "The owner ID in the form does not match the URL.");
			return webExchange.getSession()
				.doOnNext(webSession -> webSession.getAttributes().put("error", "Owner ID mismatch. Please try again."))
				.then(Mono.just("redirect:/owners/{ownerId}/edit"));
		}

		return ownerManager.saveOwner(proprietor)
			.flatMap(persistedProprietor -> webExchange.getSession()
				.doOnNext(webSession -> webSession.getAttributes().put("message", "Owner Values Updated"))
				.then(Mono.just("redirect:/owners/{ownerId}")));
	}

	/**
	 * Custom handler for displaying an owner.
	 * @param id the ID of the owner to display
	 * @return a Mono<String> with the view name and model attributes
	 */
	@GetMapping("/owners/{ownerId}")
	public Mono<String> showOwner(@PathVariable("ownerId") int id, Model viewModel, ServerWebExchange webExchange) {
		return webExchange.getSession().flatMap(webSession -> {
			Object payload = webSession.getAttribute("message");
			if (payload != null) {
				viewModel.addAttribute("message", payload);
				webSession.getAttributes().remove("message");
			}

			return ownerManager.findReactiveById(id)
				.doOnNext(proprietor -> viewModel.addAttribute("owner", proprietor))
				.map(proprietor -> "owners/ownerDetails");
		});
	}

}
