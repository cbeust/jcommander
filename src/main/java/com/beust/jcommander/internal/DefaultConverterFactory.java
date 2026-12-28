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

package com.beust.jcommander.internal;

import com.beust.jcommander.IStringConverter;
import com.beust.jcommander.IStringConverterFactory;
import com.beust.jcommander.converters.BigDecimalConverter;
import com.beust.jcommander.converters.BooleanConverter;
import com.beust.jcommander.converters.ByteOrderConverter;
import com.beust.jcommander.converters.CharArrayConverter;
import com.beust.jcommander.converters.CharsetConverter;
import com.beust.jcommander.converters.DoubleConverter;
import com.beust.jcommander.converters.DurationConverter;
import com.beust.jcommander.converters.FileConverter;
import com.beust.jcommander.converters.FloatConverter;
import com.beust.jcommander.converters.ISO8601DateConverter;
import com.beust.jcommander.converters.InetAddressConverter;
import com.beust.jcommander.converters.InstantConverter;
import com.beust.jcommander.converters.IntegerConverter;
import com.beust.jcommander.converters.LocalDateConverter;
import com.beust.jcommander.converters.LocalDateTimeConverter;
import com.beust.jcommander.converters.LocalTimeConverter;
import com.beust.jcommander.converters.LongConverter;
import com.beust.jcommander.converters.OffsetDateTimeConverter;
import com.beust.jcommander.converters.OffsetTimeConverter;
import com.beust.jcommander.converters.PeriodConverter;
import com.beust.jcommander.converters.StringConverter;
import com.beust.jcommander.converters.PathConverter;
import com.beust.jcommander.converters.URIConverter;
import com.beust.jcommander.converters.URLConverter;
import com.beust.jcommander.converters.ZonedDateTimeConverter;

import java.io.File;
import java.lang.NoClassDefFoundError;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Period;
import java.time.ZonedDateTime;
import java.util.Date;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.Map;

public class DefaultConverterFactory implements IStringConverterFactory {
  /**
   * A map of converters per class.
   */
  private static Map<Class, Class<? extends IStringConverter<?>>> classConverters;

  static {
    classConverters = Maps.newHashMap();
    classConverters.put(String.class, StringConverter.class);
    classConverters.put(Integer.class, IntegerConverter.class);
    classConverters.put(int.class, IntegerConverter.class);
    classConverters.put(Long.class, LongConverter.class);
    classConverters.put(long.class, LongConverter.class);
    classConverters.put(Float.class, FloatConverter.class);
    classConverters.put(float.class, FloatConverter.class);
    classConverters.put(Double.class, DoubleConverter.class);
    classConverters.put(double.class, DoubleConverter.class);
    classConverters.put(Boolean.class, BooleanConverter.class);
    classConverters.put(boolean.class, BooleanConverter.class);
    classConverters.put(File.class, FileConverter.class);
    classConverters.put(BigDecimal.class, BigDecimalConverter.class);
    classConverters.put(Date.class, ISO8601DateConverter.class);
    classConverters.put(URI.class, URIConverter.class);
    classConverters.put(URL.class, URLConverter.class);
    classConverters.put(char[].class, CharArrayConverter.class);
    classConverters.put(InetAddress.class, InetAddressConverter.class);
    classConverters.put(ByteOrder.class, ByteOrderConverter.class);
    classConverters.put(Charset.class, CharsetConverter.class);

    classConverters.put(Duration.class, DurationConverter.class);
    classConverters.put(Instant.class, InstantConverter.class);
    classConverters.put(LocalDate.class, LocalDateConverter.class);
    classConverters.put(LocalDateTime.class, LocalDateTimeConverter.class);
    classConverters.put(LocalTime.class, LocalTimeConverter.class);
    classConverters.put(OffsetDateTime.class, OffsetDateTimeConverter.class);
    classConverters.put(OffsetTime.class, OffsetTimeConverter.class);
    classConverters.put(Period.class, PeriodConverter.class);
    classConverters.put(ZonedDateTime.class, ZonedDateTimeConverter.class);

    try {
      classConverters.put(Path.class, PathConverter.class);
    } catch (NoClassDefFoundError ex) {
      // skip if class is not present (e.g. on Android)
    }
  }

  public Class<? extends IStringConverter<?>> getConverter(Class forType) {
    return classConverters.get(forType);
  }

}
