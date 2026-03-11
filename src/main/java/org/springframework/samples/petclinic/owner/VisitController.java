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

import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.validation.Valid;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Dave Syer
 * @author Wick Dynex
 */
@Controller
class VisitController {

	private final OwnerSearchRepository ownerRepository;

	public VisitController(OwnerSearchRepository ownerRepository) {
		this.ownerRepository = ownerRepository;
	}

	@InitBinder
	public void setAllowedFields(WebDataBinder binder) {
		binder.setDisallowedFields("id");
	}

	/**
	 * Called before each and every @RequestMapping annotated method. 2 goals: - Make sure
	 * we always have fresh data - Since we do not use the session scope, make sure that
	 * Pet object always has an id (Even though id is not part of the form fields)
	 * @param petIdentifier
	 * @return Pet
	 */
	@ModelAttribute("visit")
	public Visit loadPetWithVisit(@PathVariable("ownerId") int ownerIdentifier, @PathVariable("petId") int petIdentifier,
								  Map<String, Object> attributesMap) {
		Optional<Owner> ownerOpt = ownerRepository.findById(ownerIdentifier).blockOptional();
		Owner proprietor = ownerOpt.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + ownerIdentifier + ". Please ensure the ID is correct "));

		Pet animal = proprietor.getPet(petIdentifier);
		attributesMap.put("pet", animal);
		attributesMap.put("owner", proprietor);

		Visit appointment = new Visit();
		animal.addVisitForPet(appointment);
		return appointment;
	}

	// Spring MVC calls method loadPetWithVisit(...) before initNewVisitForm is
	// called
	@GetMapping("/owners/{ownerId}/pets/{petId}/visits/new")
	public String initNewVisitForm() {
		return "pets/createOrUpdateVisitForm";
	}

	// Spring MVC calls method loadPetWithVisit(...) before processNewVisitForm is
	// called
	@PostMapping("/owners/{ownerId}/pets/{petId}/visits/new")
	public String processNewVisitForm(@ModelAttribute Owner proprietor, @PathVariable int petIdentifier, @Valid Visit appointment,
									  BindingResult bindingErrors, RedirectAttributes flashAttributes) {
		if (bindingErrors.hasErrors()) {
			return "pets/createOrUpdateVisitForm";
		}

		proprietor.addVisitToPet(petIdentifier, appointment);
		this.ownerRepository.save(proprietor).block();
		flashAttributes.addFlashAttribute("message", "Your visit has been booked");
		return "redirect:/owners/{ownerId}";
	}

}
