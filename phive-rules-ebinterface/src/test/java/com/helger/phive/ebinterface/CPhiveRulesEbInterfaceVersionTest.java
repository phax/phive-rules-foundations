/*
 * Copyright (C) 2018-2026 Philip Helger (www.helger.com)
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
package com.helger.phive.ebinterface;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

/**
 * Test class for class {@link CPhiveRulesEbInterfaceVersion}.
 *
 * @author Philip Helger
 */
public final class CPhiveRulesEbInterfaceVersionTest
{
  @Test
  public void testBasic ()
  {
    assertNotNull (CPhiveRulesEbInterfaceVersion.BUILD_VERSION);
    assertNotEquals ("undefined", CPhiveRulesEbInterfaceVersion.BUILD_VERSION);
    assertFalse (CPhiveRulesEbInterfaceVersion.BUILD_VERSION.contains ("${"));
    assertNotNull (CPhiveRulesEbInterfaceVersion.BUILD_TIMESTAMP);
    assertNotEquals ("undefined", CPhiveRulesEbInterfaceVersion.BUILD_TIMESTAMP);
    assertFalse (CPhiveRulesEbInterfaceVersion.BUILD_TIMESTAMP.contains ("${"));
  }
}
