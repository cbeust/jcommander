package com.beust.jcommander;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Encapsulates the operations common to @Parameter and @DynamicParameter
 */
public class WrappedParameter {
  private Parameter parameter;
  private DynamicParameter dynamicParameter;

  public WrappedParameter(Parameter parameter) {
    this.parameter = parameter;
  }

  public WrappedParameter(DynamicParameter p) {
    dynamicParameter = p;
  }

  public Parameter getParameter() {
    return parameter;
  }

  public DynamicParameter getDynamicParameter() {
    return dynamicParameter;
  }

  public int arity() {
    return parameter != null ? parameter.arity() : 1;
  }

  public boolean hidden() {
    return parameter != null ? parameter.hidden() : dynamicParameter.hidden();
  }

  public boolean required() {
    return parameter != null ? parameter.required() : dynamicParameter.required();
  }

  public boolean password() {
    return parameter != null ? parameter.password() : false;
  }

  public String[] names() {
    return parameter != null ? parameter.names() : dynamicParameter.names();
  }

  public boolean variableArity() {
    return parameter != null ? parameter.variableArity() : false;
  }

  public int order() {
    return parameter != null ? parameter.order() : dynamicParameter.order();
  }

  public String category() {
    return parameter != null ? parameter.category() : dynamicParameter.category();
  }

  public String placeholder() {
    return parameter != null ? parameter.placeholder() : dynamicParameter.placeholder();
  }

  public Class<? extends IParameterValidator>[] validateWith() {
    return parameter != null ? parameter.validateWith() : dynamicParameter.validateWith();
  }

  public Class<? extends IValueValidator>[] validateValueWith() {
    return parameter != null
        ? parameter.validateValueWith()
        : dynamicParameter.validateValueWith();
  }

  public boolean echoInput() {
    return parameter != null ? parameter.echoInput() : false;
  }

  public void addValue(Parameterized parameterized, Object object, Object value) {
    try {
      addValue(parameterized, object, value, null);
    } catch (IllegalAccessException e) {
      throw new ParameterException("Couldn't set " + object + " to " + value, e);
    }
  }

  public void addValue(Parameterized parameterized, Object object, Object value, Field field)
          throws IllegalAccessException {
    if (parameter != null) {
      if (field != null) {
        Class<?> fieldClass = field.getType();
        if (fieldClass != value.getClass()) {
          if (fieldClass == boolean.class || fieldClass == Boolean.class)
            value = Boolean.parseBoolean(value.toString());
          else if (fieldClass == byte.class || fieldClass == Byte.class)
            value = Byte.parseByte(value.toString());
          else if (fieldClass == short.class || fieldClass == Short.class)
            value = Short.parseShort(value.toString());
          else if (fieldClass == int.class || fieldClass == Integer.class)
            value = Integer.parseInt(value.toString());
          else if (fieldClass == long.class || fieldClass == Long.class)
            value = Long.parseLong(value.toString());
          else if (fieldClass == char.class || fieldClass == Character.class)
            value = value.toString().charAt(0);
          else if (fieldClass == float.class || fieldClass == Float.class)
            value = Float.parseFloat(value.toString());
          else if (fieldClass == double.class || fieldClass == Double.class)
            value = Double.parseDouble(value.toString());
          else {
            try {
              value = fieldClass.getConstructor(value.getClass()).newInstance(value);
            } catch (InstantiationException | InvocationTargetException | NoSuchMethodException e) {
              e.printStackTrace();
            }
          }
        }
        field.set(object, value);
      } else {
        parameterized.set(object, value);
      }
    } else {
      String a = dynamicParameter.assignment();
      String sv = value.toString();

      int aInd = sv.indexOf(a);
      if (aInd == -1) {
        throw new ParameterException(
            "Dynamic parameter expected a value of the form a" + a + "b"
                + " but got:" + sv);
      }
      callPut(object, parameterized, sv.substring(0, aInd), sv.substring(aInd + a.length()));
    }
  }

  private void callPut(Object object, Parameterized parameterized, String key, String value) {
    Object target = parameterized.get(object);
    if (target == null) {
      Map<String, String> map = newDynamicMap(parameterized);
      map.put(key, value);
      parameterized.set(object, map);
      return;
    }

    try {
      Method m;
      m = findPut(parameterized.getType());
      m.invoke(target, key, value);
    } catch (SecurityException | IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
      e.printStackTrace();
    }
  }

  @SuppressWarnings("unchecked")
  private Map<String, String> newDynamicMap(Parameterized parameterized) {
    Class<?> type = parameterized.getType();
    if (Modifier.isAbstract(type.getModifiers())) {
      if (type.isAssignableFrom(HashMap.class)) return new HashMap<>();
      if (type.isAssignableFrom(TreeMap.class)) return new TreeMap<>();
      if (type.isAssignableFrom(ConcurrentHashMap.class)) return new ConcurrentHashMap<>();
      if (type.isAssignableFrom(ConcurrentSkipListMap.class)) return new ConcurrentSkipListMap<>();
    }

    try {
      return (Map<String, String>) type.getConstructor().newInstance();
    } catch (ReflectiveOperationException e) {
      throw new ParameterException("Initialize @DynamicParameter " + parameterized.getName()
          + " of type " + type.getName() + " explicitly.", e);
    }
  }

  private Method findPut(Class<?> cls) throws SecurityException, NoSuchMethodException {
    return cls.getMethod("put", Object.class, Object.class);
  }

  public String getAssignment() {
    return dynamicParameter != null ? dynamicParameter.assignment() : "";
  }

  public boolean isHelp() {
    return parameter != null && parameter.help();
  }

  public boolean isNonOverwritableForced() {
      return parameter != null && parameter.forceNonOverwritable();
  }
}
