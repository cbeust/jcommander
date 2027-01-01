package com.beust.jcommander.converters;

import com.beust.jcommander.IStringConverter;
import com.beust.jcommander.ParameterException;

import java.util.EnumSet;
import java.util.Locale;

/**
 * A converter to parse enums
 * @param <T> the enum type
 * @author simon04
 */
public class EnumConverter<T extends Enum<T>> implements IStringConverter<T> {

  private final String optionName;
  private final Class<T> clazz;

  /**
   * Constructs a new converter.
   * @param optionName the option name for error reporting
   * @param clazz the enum class
   */
  public EnumConverter(String optionName, Class<T> clazz) {
    this.optionName = optionName;
    this.clazz = clazz;
  }

  @Override
  public T convert(String value) {
    String upperValue = value.toUpperCase(Locale.ROOT);
    for (T constant : EnumSet.allOf(clazz)) {
      // the toString method may be overridden, causing what is printed (or what user types) is different from it's declared name
      if (constant.name().equals(value) || constant.name().equals(upperValue)
          || constant.toString().equals(value) || constant.toString().equals(upperValue)) {
        return constant;
      }
    }
    // Fallback for mixed-case enum names / toString labels: only tried after every exact and
    // upper-case normalized match above, so existing resolution precedence is preserved.
    String lowerValue = value.toLowerCase(Locale.ROOT);
    for (T constant : EnumSet.allOf(clazz)) {
      if (constant.name().toLowerCase(Locale.ROOT).equals(lowerValue)
          || constant.toString().toLowerCase(Locale.ROOT).equals(lowerValue)) {
        return constant;
      }
    }
    throw new ParameterException("Invalid value for " + optionName + " parameter. Allowed values:" +
            EnumSet.allOf(clazz));
  }
}
