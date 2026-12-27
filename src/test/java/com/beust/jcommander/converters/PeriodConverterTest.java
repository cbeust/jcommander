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

import java.time.Period;

/** Tests {@link PeriodConverter}. */
public class PeriodConverterTest {

  /** The converter under test, configured to report errors for {@code --period}. */
  private final PeriodConverter converter = new PeriodConverter("--period");

  /**
   * Supplies periods covering zero, multiple calendar units, weeks and negative values.
   *
   * @return pairs of input strings and expected periods
   */
  @DataProvider
  public static Object[][] periods() {
    return new Object[][]{
            {"P0D", Period.ZERO},
            {"P1Y2M3D", Period.of(1, 2, 3)},
            {"P2W", Period.ofDays(14)},
            {"-P5M", Period.ofMonths(-5)}
    };
  }

  /**
   * Checks the years, months and days in the converted period.
   *
   * @param value the ISO-8601 input
   * @param expected the expected period
   */
  @Test(dataProvider = "periods")
  public void convertsIsoPeriod(String value, Period expected) {
    assertThat(converter.convert(value)).isEqualTo(expected);
  }

  /** Checks that the error message identifies the option and the invalid period. */
  @Test(expectedExceptions = ParameterException.class,
          expectedExceptionsMessageRegExp = "\"--period\": couldn't convert \"PT5M\" to a Period")
  public void reportsInvalidPeriod() {
    converter.convert("PT5M");
  }

  /** Checks that overflow when converting weeks to days produces a {@link ParameterException}. */
  @Test(expectedExceptions = ParameterException.class)
  public void reportsOverflowWhenConvertingWeeksToDays() {
    converter.convert("P2147483647W");
  }
}
