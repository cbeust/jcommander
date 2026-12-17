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

import java.time.Duration;
import java.time.format.DateTimeParseException;

/**
 * Converts an ISO-8601 duration such as {@code PT1M30S} to a {@link Duration}.
 */
public final class DurationConverter extends BaseConverter<Duration> {

  /**
   * Constructs a duration converter for the given option.
   *
   * @param optionName the option name to include in error messages
   */
  public DurationConverter(String optionName) {
    super(optionName);
  }

  /**
   * Parses the option value using {@link Duration#parse(CharSequence)}.
   * Each day represents exactly 24 hours.
   *
   * @param value the duration text
   * @return the parsed duration
   * @throws ParameterException if the duration is invalid or out of range
   * @throws NullPointerException if {@code value} is {@code null}
   */
  @Override
  public Duration convert(String value) {
    try {
      return Duration.parse(value);
    } catch (DateTimeParseException e) {
      throw new ParameterException(getErrorString(value, "a Duration"), e);
    }
  }
}
