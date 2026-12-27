/**
 * Copyright (C) 2010 the original author or authors.
 * See the notice.md file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.beust.jcommander.converters;

import com.beust.jcommander.ParameterException;
import org.testng.annotations.DataProvider;

import static org.assertj.core.api.Assertions.assertThat;
import org.testng.annotations.Test;

import java.time.Duration;

/** Tests {@link DurationConverter}. */
public class DurationConverterTest {

  /** The converter under test, configured to report errors for {@code --timeout}. */
  private final DurationConverter converter = new DurationConverter("--timeout");

  /**
   * Supplies zero, multi-unit, fractional and negative durations.
   *
   * @return pairs of input strings and expected durations
   */
  @DataProvider
  public static Object[][] durations() {
    return new Object[][]{
            {"PT0S", Duration.ZERO},
            {"P1DT2H", Duration.ofHours(26)},
            {"PT1.000000001S", Duration.ofSeconds(1, 1)},
            {"-PT5M", Duration.ofMinutes(-5)}
    };
  }

  /**
   * Checks that conversion preserves the duration down to the nanosecond.
   *
   * @param value the ISO-8601 input
   * @param expected the expected duration
   */
  @Test(dataProvider = "durations")
  public void convertsIsoDuration(String value, Duration expected) {
    assertThat(converter.convert(value)).isEqualTo(expected);
  }

  /** Checks that the error message identifies the option and the invalid duration. */
  @Test(expectedExceptions = ParameterException.class,
          expectedExceptionsMessageRegExp = "\"--timeout\": couldn't convert \"5m\" to a Duration")
  public void reportsInvalidDuration() {
    converter.convert("5m");
  }
}
