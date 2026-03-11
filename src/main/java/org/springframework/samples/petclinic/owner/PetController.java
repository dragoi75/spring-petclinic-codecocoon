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

	private static final String VIEWS_PET_MANAGE_FORM = "pets/createOrUpdatePetForm";

	private final OwnerSearchRepository proprietorRepository;

	private final PetTypeDao breedDao;

	public PetController(OwnerSearchRepository proprietorRepository, PetTypeDao breedDao) {
		this.proprietorRepository = proprietorRepository;
		this.breedDao = breedDao;
	}

	@ModelAttribute("types")
	public Collection<PetType> populatePetTypes() {
		return this.breedDao.findAllByOrderByName().collectList().block();
	}

	@ModelAttribute("owner")
	public Owner findOwner(@PathVariable("ownerId") int proprietorId) {
		Optional<Owner> maybeProprietor = this.proprietorRepository.findById(proprietorId).blockOptional();
		Owner proprietor = maybeProprietor.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + proprietorId + ". Please ensure the ID is correct "));
		return proprietor;
	}

	@ModelAttribute("pet")
	public Pet findPet(@PathVariable("ownerId") int proprietorId,
			@PathVariable(name = "petId", required = false) Integer animalId) {

		if (animalId == null) {
			return new Pet();
		}

		Optional<Owner> maybeProprietor = this.proprietorRepository.findById(proprietorId).blockOptional();
		Owner proprietor = maybeProprietor.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + proprietorId + ". Please ensure the ID is correct "));
		return proprietor.getPet(animalId);
	}

	@InitBinder("owner")
	public void initOwnerBinder(WebDataBinder binderAdapter) {
		binderAdapter.setDisallowedFields("id");
	}

	@InitBinder("pet")
	public void initPetBinder(WebDataBinder binderAdapter) {
		binderAdapter.setValidator(new PetValidatorImpl());
	}

	@GetMapping("/pets/new")
	public String initCreationForm(Owner proprietor, ModelMap viewState) {
		Pet animal = new Pet();
		proprietor.addNewPet(animal);
		return VIEWS_PET_MANAGE_FORM;
	}

	@PostMapping("/pets/new")
	public String processCreationForm(Owner proprietor, @Valid Pet animal, BindingResult bindingErrors,
									  RedirectAttributes flashAttributes) {

		if (StringUtils.hasText(animal.getName()) && animal.isNew() && proprietor.getPet(animal.getName(), true) != null)
			bindingErrors.rejectValue("name", "duplicate", "already exists");

		LocalDate today = LocalDate.now();
		if (animal.getBirthDate() != null && animal.getBirthDate().isAfter(today)) {
			bindingErrors.rejectValue("birthDate", "typeMismatch.birthDate");
		}

		if (bindingErrors.hasErrors()) {
			return VIEWS_PET_MANAGE_FORM;
		}

		proprietor.addNewPet(animal);
		var savePublisher = this.proprietorRepository.save(proprietor);
		if (savePublisher != null) {
			savePublisher.block();
		}
		flashAttributes.addFlashAttribute("message", "New Pet has been Added");
		return "redirect:/owners/{ownerId}";
	}

	@GetMapping("/pets/{petId}/edit")
	public String initUpdateForm() {
		return VIEWS_PET_MANAGE_FORM;
	}

	@PostMapping("/pets/{petId}/edit")
	public String processUpdateForm(Owner proprietor, @Valid Pet animal, BindingResult bindingErrors,
									RedirectAttributes flashAttributes) {

		String animalName = animal.getName();

		// checking if the pet name already exists for the owner
		if (StringUtils.hasText(animalName)) {
			Pet currentAnimal = proprietor.getPet(animalName, false);
			if (currentAnimal != null && !currentAnimal.getId().equals(animal.getId())) {
				bindingErrors.rejectValue("name", "duplicate", "already exists");
			}
		}

		LocalDate today = LocalDate.now();
		if (animal.getBirthDate() != null && animal.getBirthDate().isAfter(today)) {
			bindingErrors.rejectValue("birthDate", "typeMismatch.birthDate");
		}

		if (bindingErrors.hasErrors()) {
			return VIEWS_PET_MANAGE_FORM;
		}

		updatePetInfo(proprietor, animal);
		flashAttributes.addFlashAttribute("message", "Pet details has been edited");
		return "redirect:/owners/{ownerId}";
	}

	/**
	 * Updates the pet details if it exists or adds a new pet to the owner.
	 * @param proprietor The owner of the pet
	 * @param animal The pet with updated details
	 */
	private void updatePetInfo(Owner proprietor, Pet animal) {
		Pet currentAnimal = proprietor.getPet(animal.getId());
		if (currentAnimal != null) {
			// Update existing pet's properties
			currentAnimal.setName(animal.getName());
			currentAnimal.setBirthDate(animal.getBirthDate());
			currentAnimal.setType(animal.getType());
		}
		else {
			proprietor.addNewPet(animal);
		}
		var savePublisher = this.proprietorRepository.save(proprietor);
		if (savePublisher != null) {
			savePublisher.block();
		}
	}

}
