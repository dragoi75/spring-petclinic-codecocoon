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

import java.util.ArrayList;
import java.util.List;

import org.springframework.core.style.ToStringCreator;
import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import org.springframework.samples.petclinic.model.Individual;
import org.springframework.util.Assert;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;

/**
 * Simple JavaBean domain object representing an owner.
 *
 * @author Ken Krebs
 * @author Juergen Hoeller
 * @author Sam Brannen
 * @author Michael Isvy
 * @author Oliver Drotbohm
 * @author Wick Dynex
 */
@Table("owners")
public class Owner extends Individual {

	@Column("address")
	@NotBlank
	private String address;

	@Column("city")
	@NotBlank
	private String city;

	@Column("telephone")
	@NotBlank
	@Pattern(regexp = "\\d{10}", message = "{telephone.invalid}")
	private String telephone;

	@Transient
	private final List<Pet> animalList = new ArrayList<>();

	public String getAddress() {
		return this.address;
	}

	public void setAddress(String location) {
		this.address = location;
	}

	public String getCity() {
		return this.city;
	}

	public void setCity(String town) {
		this.city = town;
	}

	public String getTelephone() {
		return this.telephone;
	}

	public void setTelephone(String phoneNumber) {
		this.telephone = phoneNumber;
	}

	public List<Pet> getPets() {
		return this.animalList;
	}

	public void addNewPet(Pet newCompanion) {
		getPets().add(newCompanion);
	}

	/**
	 * Return the Pet with the given name, or null if none found for this Owner.
	 * @param label to test
	 * @return the Pet with the given name, or null if no such Pet exists for this Owner
	 */
	public Pet getPet(String label) {
		return getPet(label, false);
	}

	/**
	 * Return the Pet with the given id, or null if none found for this Owner.
	 * @param key to test
	 * @return the Pet with the given id, or null if no such Pet exists for this Owner
	 */
	public Pet getPet(Integer key) {
		for (Pet newCompanion : getPets()) {
			if (!newCompanion.isNew()) {
				Integer componentKey = newCompanion.getId();
				if (componentKey.equals(key)) {
					return newCompanion;
				}
			}
		}
		return null;
	}

	/**
	 * Return the Pet with the given name, or null if none found for this Owner.
	 * @param label to test
	 * @param skipRecent whether to ignore new pets (pets that are not saved yet)
	 * @return the Pet with the given name, or null if no such Pet exists for this Owner
	 */
	public Pet getPet(String label, boolean skipRecent) {
		for (Pet newCompanion : getPets()) {
			String comparisonLabel = newCompanion.getName();
			if (comparisonLabel != null && comparisonLabel.equalsIgnoreCase(label)) {
				if (!skipRecent || !newCompanion.isNew()) {
					return newCompanion;
				}
			}
		}
		return null;
	}

	@Override
	public String toString() {
		return new ToStringCreator(this).append("id", this.getId())
			.append("new", this.isNew())
			.append("lastName", this.getLastName())
			.append("firstName", this.getFirstName())
			.append("address", this.address)
			.append("city", this.city)
			.append("telephone", this.telephone)
			.toString();
	}

	/**
	 * Sets the petId on the given {@link Visit}.
	 * @param animalKey the identifier of the {@link Pet}, must not be {@literal null}.
	 * @param appointment the visit to add, must not be {@literal null}.
	 */
	public void addPetVisit(Integer animalKey, Visit appointment) {
		// Validate that the pet exists
		Pet newCompanion = getPet(animalKey);
		Assert.notNull(newCompanion, "Invalid Pet identifier!");

		// Set the petId on the visit directly
		appointment.setPetId(animalKey);

		// For backward compatibility, still add to the pet's visits collection
		newCompanion.getVisits().add(appointment);
	}

}
