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

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.samples.petclinic.system.TestTransactionConfig;
import org.springframework.test.context.aot.DisabledInAotMode;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Import(TestTransactionConfig.class)
@SpringBootTest
@DisabledInAotMode
public class OwnerServiceTransactionTest {

	@Autowired
	ReactiveOwnerService ownerService;

	@Autowired
	TestTransactionConfig transactionConfig;

	@Test
	public void shouldStartTransaction() {
		var owner = ownerService.findReactiveById(1).block();
		ownerService.saveOwner(owner).block();

		assertEquals(3, transactionConfig.getCount());
	}

}
