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
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.samples.petclinic.model.NamedElement;

/**
 * Simple business object representing a pet.
 *
 * @author Ken Krebs
 * @author Juergen Hoeller
 * @author Sam Brannen
 * @author Wick Dynex
 */
@Table("pets")
public class Pet extends NamedElement {

	@Column("birth_date")
	@DateTimeFormat(pattern = "yyyy-MM-dd")
	private LocalDate birthDate;

	@Column("type_id")
	private Integer typeId;

	@Column("owner_id")
	private Integer ownerId;

	@Transient
	private PetType petKind;

	@Transient
	private final Set<Visit> visitSet = new LinkedHashSet<>();

	public void setBirthDate(LocalDate dateOfBirth) {
		this.birthDate = dateOfBirth;
	}

	public LocalDate getBirthDate() {
		return this.birthDate;
	}

	public PetType getType() {
		return this.petKind;
	}

	public void setType(PetType petKind) {
		this.petKind = petKind;
		if (petKind != null) {
			this.typeId = petKind.getId();
		}
	}

	public Integer getTypeId() {
		return this.typeId;
	}

	public void setTypeId(Integer petKindId) {
		this.typeId = petKindId;
	}

	public Integer getOwnerId() {
		return this.ownerId;
	}

	public void setOwnerId(Integer proprietorId) {
		this.ownerId = proprietorId;
	}

	public Collection<Visit> getVisits() {
		return this.visitSet;
	}

	public void addVisitToPet(Visit appointment) {
		// Set the petId on the visit
		appointment.setPetId(this.getId());
		// Still add to transient collection for backward compatibility
		getVisits().add(appointment);
	}

}
