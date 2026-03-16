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

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.validation.Valid;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Wick Dynex
 */
@Controller
@RequestMapping("/owners/{ownerId}")
class PetController {

	private static final String PETS_CREATE_UPDATE_VIEW = "pets/createOrUpdatePetForm";

	private final OwnerDao ownerDao;

	private final PetTypeDao petTypeDao;

	public PetController(OwnerDao ownerDao, PetTypeDao petTypeDao) {
		this.ownerDao = ownerDao;
		this.petTypeDao = petTypeDao;
	}

	@ModelAttribute("types")
	public Collection<PetType> populatePetTypes() {
		return this.petTypeDao.findAllByOrderByName().collectList().block();
	}

	@ModelAttribute("owner")
	public Owner findOwner(@PathVariable("ownerId") int targetId) {
		Optional<Owner> foundOwnerOpt = this.ownerDao.findById(targetId).blockOptional();
		Owner foundOwner = foundOwnerOpt.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + targetId + ". Please ensure the ID is correct "));
		return foundOwner;
	}

	@ModelAttribute("pet")
	public Pet findPet(@PathVariable("ownerId") int targetId,
			@PathVariable(name = "petId", required = false) Integer petIdentifier) {

		if (petIdentifier == null) {
			return new Pet();
		}

		Optional<Owner> foundOwnerOpt = this.ownerDao.findById(targetId).blockOptional();
		Owner foundOwner = foundOwnerOpt.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + targetId + ". Please ensure the ID is correct "));
		return foundOwner.getPet(petIdentifier);
	}

	@InitBinder("owner")
	public void initOwnerBinder(WebDataBinder binder) {
		binder.setDisallowedFields("id");
	}

	@InitBinder("pet")
	public void initPetBinder(WebDataBinder binder) {
		binder.setValidator(new PetVerifier());
	}

	@GetMapping("/pets/new")
	public String initCreationForm(Owner foundOwner, ModelMap viewModel) {
		Pet petInstance = new Pet();
		foundOwner.addNewPet(petInstance);
		return PETS_CREATE_UPDATE_VIEW;
	}

	@PostMapping("/pets/new")
	public String processCreationForm(Owner foundOwner, @Valid Pet petInstance, BindingResult validationResult,
									  RedirectAttributes redirectAttrs) {

		if (StringUtils.hasText(petInstance.getName()) && petInstance.isNew() && foundOwner.getPet(petInstance.getName(), true) != null)
			validationResult.rejectValue("name", "duplicate", "already exists");

		LocalDate today = LocalDate.now();
		if (petInstance.getBirthDate() != null && petInstance.getBirthDate().isAfter(today)) {
			validationResult.rejectValue("birthDate", "typeMismatch.birthDate");
		}

		if (validationResult.hasErrors()) {
			return PETS_CREATE_UPDATE_VIEW;
		}

		foundOwner.addNewPet(petInstance);
		this.ownerDao.save(foundOwner).block();
		redirectAttrs.addFlashAttribute("message", "New Pet has been Added");
		return "redirect:/owners/{ownerId}";
	}

	@GetMapping("/pets/{petId}/edit")
	public String initUpdateForm() {
		return PETS_CREATE_UPDATE_VIEW;
	}

	@PostMapping("/pets/{petId}/edit")
	public String processUpdateForm(Owner foundOwner, @Valid Pet petInstance, BindingResult validationResult,
									RedirectAttributes redirectAttrs) {

		String name = petInstance.getName();

		// checking if the pet name already exists for the owner
		if (StringUtils.hasText(name)) {
			Pet currentPet = foundOwner.getPet(name, false);
			if (currentPet != null && !currentPet.getId().equals(petInstance.getId())) {
				validationResult.rejectValue("name", "duplicate", "already exists");
			}
		}

		LocalDate today = LocalDate.now();
		if (petInstance.getBirthDate() != null && petInstance.getBirthDate().isAfter(today)) {
			validationResult.rejectValue("birthDate", "typeMismatch.birthDate");
		}

		if (validationResult.hasErrors()) {
			return PETS_CREATE_UPDATE_VIEW;
		}

		saveOrUpdatePet(foundOwner, petInstance);
		redirectAttrs.addFlashAttribute("message", "Pet details has been edited");
		return "redirect:/owners/{ownerId}";
	}

	/**
	 * Updates the pet details if it exists or adds a new pet to the owner.
	 * @param foundOwner The owner of the pet
	 * @param petInstance The pet with updated details
	 */
	private void saveOrUpdatePet(Owner foundOwner, Pet petInstance) {
		Pet currentPet = foundOwner.getPet(petInstance.getId());
		if (currentPet != null) {
			// Update existing pet's properties
			currentPet.setName(petInstance.getName());
			currentPet.setBirthDate(petInstance.getBirthDate());
			currentPet.setType(petInstance.getType());
		}
		else {
			foundOwner.addNewPet(petInstance);
		}
		this.ownerDao.save(foundOwner).block();
	}

}
