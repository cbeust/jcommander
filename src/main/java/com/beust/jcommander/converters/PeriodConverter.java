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

import java.time.Period;
import java.time.format.DateTimeParseException;

/**
 * Converts an ISO-8601 period such as {@code P1Y2M3D} to a {@link Period}.
 */
public final class PeriodConverter extends BaseConverter<Period> {

  /**
   * Constructs a period converter for the given option.
   *
   * @param optionName the option name to include in error messages
   */
  public PeriodConverter(String optionName) {
    super(optionName);
  }

  /**
   * Parses the option value using {@link Period#parse(CharSequence)}.
   * Each week contributes seven days to the resulting period.
   *
   * @param value the period text
   * @return the parsed period
   * @throws ParameterException if the period is invalid or out of range
   * @throws NullPointerException if {@code value} is {@code null}
   */
  @Override
  public Period convert(String value) {
    try {
      return Period.parse(value);
    } catch (DateTimeParseException | ArithmeticException e) {
      throw new ParameterException(getErrorString(value, "a Period"), e);
    }
  }
}
