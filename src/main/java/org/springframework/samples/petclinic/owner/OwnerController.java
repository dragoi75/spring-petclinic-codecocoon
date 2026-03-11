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
import java.util.Optional;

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
import org.springframework.web.servlet.ModelAndView;

import jakarta.validation.Valid;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Wick Dynex
 */
@Controller
class OwnerController {

	private static final String VIEWS_ENTITY_CREATE_OR_UPDATE_FORM = "owners/createOrUpdateOwnerForm";

	private final OwnerSearchRepository searchRepository;

	public OwnerController(OwnerSearchRepository searchRepository) {
		this.searchRepository = searchRepository;
	}

	@InitBinder
	public void setAllowedFields(WebDataBinder binder) {
		binder.setDisallowedFields("id");
	}

	@ModelAttribute("owner")
	public Owner findOwner(@PathVariable(name = "ownerId", required = false) Integer id) {
		return id == null ? new Owner()
				: this.searchRepository.findById(id)
					.blockOptional()
					.orElseThrow(() -> new IllegalArgumentException("Owner not found with id: " + id
							+ ". Please ensure the ID is correct " + "and the owner exists in the database."));
	}

	@GetMapping("/owners/new")
	public String initCreationForm() {
		return VIEWS_ENTITY_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/owners/new")
	public String processCreationForm(@Valid Owner proprietor, BindingResult binding, RedirectAttributes flashAttributes) {
		if (binding.hasErrors()) {
			flashAttributes.addFlashAttribute("error", "There was an error in creating the owner.");
			return VIEWS_ENTITY_CREATE_OR_UPDATE_FORM;
		}

		this.searchRepository.save(proprietor).block();
		flashAttributes.addFlashAttribute("message", "New Owner Created");
		return "redirect:/owners/" + proprietor.getId();
	}

	@GetMapping("/owners/find")
	public String initFindForm() {
		return "owners/findOwners";
	}

	@GetMapping("/owners")
	public String processFindForm(@RequestParam(defaultValue = "1") int index, Owner proprietor, BindingResult binding,
								  Model viewData) {
		// allow parameterless GET request for /owners to return all records
		if (proprietor.getLastName() == null) {
			proprietor.setLastName(""); // empty string signifies broadest possible search
		}

		// find owners by last name
		List<Owner> searchResults = findOwnersByLastNamePaginated(index, proprietor.getLastName());
		if (searchResults.isEmpty()) {
			// no owners found
			binding.rejectValue("lastName", "notFound", "not found");
			return "owners/findOwners";
		}

		if (searchResults.size() == 1) {
			// 1 owner found
			proprietor = searchResults.iterator().next();
			return "redirect:/owners/" + proprietor.getId();
		}

		// multiple owners found
		return populateOwnersListModel(index, viewData, searchResults);
	}

	private String populateOwnersListModel(int index, Model viewData, List<Owner> entityList) {
		viewData.addAttribute("currentPage", index);
		// model.addAttribute("totalPages", paginated.getTotalPages());
		// model.addAttribute("totalItems", paginated.getTotalElements());
		viewData.addAttribute("listOwners", entityList);
		return "owners/ownersList";
	}

	private List<Owner> findOwnersByLastNamePaginated(int index, String surname) {
		int limit = 5;
		Pageable paginationRequest = PageRequest.of(index - 1, limit);
		return searchRepository.findByLastNameStartingWith(surname, paginationRequest).collectList().block();
	}

	@GetMapping("/owners/{ownerId}/edit")
	public String initUpdateOwnerForm() {
		return VIEWS_ENTITY_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/owners/{ownerId}/edit")
	public String processUpdateOwnerForm(@Valid Owner proprietor, BindingResult binding, @PathVariable("ownerId") int id,
										 RedirectAttributes flashAttributes) {
		if (binding.hasErrors()) {
			flashAttributes.addFlashAttribute("error", "There was an error in updating the owner.");
			return VIEWS_ENTITY_CREATE_OR_UPDATE_FORM;
		}

		if (proprietor.getId() != id) {
			binding.rejectValue("id", "mismatch", "The owner ID in the form does not match the URL.");
			flashAttributes.addFlashAttribute("error", "Owner ID mismatch. Please try again.");
			return "redirect:/owners/{ownerId}/edit";
		}

		proprietor.setId(id);
		this.searchRepository.save(proprietor).block();
		flashAttributes.addFlashAttribute("message", "Owner Values Updated");
		return "redirect:/owners/{ownerId}";
	}

	/**
	 * Custom handler for displaying an owner.
	 * @param id the ID of the owner to display
	 * @return a ModelMap with the model attributes for the view
	 */
	@GetMapping("/owners/{ownerId}")
	public ModelAndView showOwner(@PathVariable("ownerId") int id) {
		ModelAndView modelAndView = new ModelAndView("owners/ownerDetails");
		Optional<Owner> maybeEntity = this.searchRepository.findById(id).blockOptional();
		Owner proprietor = maybeEntity.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + id + ". Please ensure the ID is correct "));
		modelAndView.addObject(proprietor);
		return modelAndView;
	}

}
