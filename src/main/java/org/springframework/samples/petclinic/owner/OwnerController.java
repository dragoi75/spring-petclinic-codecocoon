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

import org.springframework.data.domain.Page;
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

	private static final String OWNER_FORM_VIEW = "owners/createOrUpdateOwnerForm";

	private final OwnerDao ownerDaoInstance;

	public OwnerController(OwnerDao ownerDaoInstance) {
		this.ownerDaoInstance = ownerDaoInstance;
	}

	@InitBinder
	public void setAllowedFields(WebDataBinder webBinder) {
		webBinder.setDisallowedFields("id");
	}

	@ModelAttribute("owner")
	public Owner findOwner(@PathVariable(name = "ownerId", required = false) Integer entityId) {
		return entityId == null ? new Owner()
				: this.ownerDaoInstance.findById(entityId)
					.orElseThrow(() -> new IllegalArgumentException("Owner not found with id: " + entityId
							+ ". Please ensure the ID is correct " + "and the owner exists in the database."));
	}

	@GetMapping("/owners/new")
	public String initCreationForm() {
		return OWNER_FORM_VIEW;
	}

	@PostMapping("/owners/new")
	public String processCreationForm(@Valid Owner subject, BindingResult bindingOutcome,
			RedirectAttributes flashAttributes) {
		if (bindingOutcome.hasErrors()) {
			flashAttributes.addFlashAttribute("error", "There was an error in creating the owner.");
			return OWNER_FORM_VIEW;
		}

		this.ownerDaoInstance.save(subject);
		flashAttributes.addFlashAttribute("message", "New Owner Created");
		return "redirect:/owners/" + subject.getId();
	}

	@GetMapping("/owners/find")
	public String initFindForm() {
		return "owners/findOwners";
	}

	@GetMapping("/owners")
	public String processFindForm(@RequestParam(defaultValue = "1") int index, Owner subject,
			BindingResult bindingOutcome, Model viewData) {
		// allow parameterless GET request for /owners to return all records
		if (subject.getLastName() == null) {
			subject.setLastName(""); // empty string signifies broadest possible search
		}

		// find owners by last name
		Page<Owner> resultsPage = findOwnersByLastNamePaginated(index, subject.getLastName());
		if (resultsPage.isEmpty()) {
			// no owners found
			bindingOutcome.rejectValue("lastName", "notFound", "not found");
			return "owners/findOwners";
		}

		if (resultsPage.getTotalElements() == 1) {
			// 1 owner found
			subject = resultsPage.iterator().next();
			return "redirect:/owners/" + subject.getId();
		}

		// multiple owners found
		return populatePaginationModel(index, viewData, resultsPage);
	}

	private String populatePaginationModel(int index, Model viewData, Page<Owner> pagedResults) {
		List<Owner> ownerCollection = pagedResults.getContent();
		viewData.addAttribute("currentPage", index);
		viewData.addAttribute("totalPages", pagedResults.getTotalPages());
		viewData.addAttribute("totalItems", pagedResults.getTotalElements());
		viewData.addAttribute("listOwners", ownerCollection);
		return "owners/ownersList";
	}

	private Page<Owner> findOwnersByLastNamePaginated(int index, String surname) {
		int limit = 5;
		Pageable pagination = PageRequest.of(index - 1, limit);
		return ownerDaoInstance.findByLastNameStartingWith(surname, pagination);
	}

	@GetMapping("/owners/{ownerId}/edit")
	public String initUpdateOwnerForm() {
		return OWNER_FORM_VIEW;
	}

	@PostMapping("/owners/{ownerId}/edit")
	public String processUpdateOwnerForm(@Valid Owner subject, BindingResult bindingOutcome,
			@PathVariable("ownerId") int entityId, RedirectAttributes flashAttributes) {
		if (bindingOutcome.hasErrors()) {
			flashAttributes.addFlashAttribute("error", "There was an error in updating the owner.");
			return OWNER_FORM_VIEW;
		}

		if (subject.getId() != entityId) {
			bindingOutcome.rejectValue("id", "mismatch", "The owner ID in the form does not match the URL.");
			flashAttributes.addFlashAttribute("error", "Owner ID mismatch. Please try again.");
			return "redirect:/owners/{ownerId}/edit";
		}

		subject.setId(entityId);
		this.ownerDaoInstance.save(subject);
		flashAttributes.addFlashAttribute("message", "Owner Values Updated");
		return "redirect:/owners/{ownerId}";
	}

	/**
	 * Custom handler for displaying an owner.
	 * @param entityId the ID of the owner to display
	 * @return a ModelMap with the model attributes for the view
	 */
	@GetMapping("/owners/{ownerId}")
	public ModelAndView showOwner(@PathVariable("ownerId") int entityId) {
		ModelAndView modelAndViewObj = new ModelAndView("owners/ownerDetails");
		Optional<Owner> optionalEntity = this.ownerDaoInstance.findById(entityId);
		Owner subject = optionalEntity.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + entityId + ". Please ensure the ID is correct "));
		modelAndViewObj.addObject(subject);
		return modelAndViewObj;
	}

}
