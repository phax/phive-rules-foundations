/*
 * Copyright (C) 2020-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.phive.finvoice;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

/**
 * Test class for class {@link CPhiveRulesFinvoiceVersion}.
 *
 * @author Philip Helger
 */
public final class CPhiveRulesFinvoiceVersionTest
{
  @Test
  public void testBasic ()
  {
    assertNotNull (CPhiveRulesFinvoiceVersion.BUILD_VERSION);
    assertNotEquals ("undefined", CPhiveRulesFinvoiceVersion.BUILD_VERSION);
    assertFalse (CPhiveRulesFinvoiceVersion.BUILD_VERSION.contains ("${"));
    assertNotNull (CPhiveRulesFinvoiceVersion.BUILD_TIMESTAMP);
    assertNotEquals ("undefined", CPhiveRulesFinvoiceVersion.BUILD_TIMESTAMP);
    assertFalse (CPhiveRulesFinvoiceVersion.BUILD_TIMESTAMP.contains ("${"));
  }
}
