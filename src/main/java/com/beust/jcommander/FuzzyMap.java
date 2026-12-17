package com.beust.jcommander;

import com.beust.jcommander.internal.Maps;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Helper class to perform fuzzy key look ups: looking up case insensitive or
 * abbreviated keys.
 */
public class FuzzyMap {
  interface IKey {
    String getName();
  }

  public static <V> V findInMap(Map<? extends IKey, V> map, IKey name,
      boolean caseSensitive, boolean allowAbbreviations) {
    if (allowAbbreviations) {
      return findAbbreviatedValue(map, name, caseSensitive);
    } else {
      if (caseSensitive) {
        return map.get(name);
      } else {
        String normalizedName = Strings.toLowerCase(name.getName());
        for (IKey c : map.keySet()) {
          if (Strings.toLowerCase(c.getName()).equals(normalizedName)) {
            return map.get(c);
          }
        }
      }
    }
    return null;
  }

  private static <V> V findAbbreviatedValue(Map<? extends IKey, V> map, IKey name,
      boolean caseSensitive) {
    String string = name.getName();
    String normalizedString = caseSensitive ? string : Strings.toLowerCase(string);
    Map<String, V> results = Maps.newHashMap();
    for (IKey c : map.keySet()) {
      String n = c.getName();
      String normalizedName = caseSensitive ? n : Strings.toLowerCase(n);
      if (normalizedName.equals(normalizedString)) {
        // An exact match always wins over abbreviations of longer names
        return map.get(c);
      }
      boolean match = normalizedName.startsWith(normalizedString);
      if (match) {
        results.put(n, map.get(c));
      }
    }

    // Several names may belong to the same option or command, which is not ambiguous
    Set<V> distinctValues = Collections.newSetFromMap(new IdentityHashMap<>());
    distinctValues.addAll(results.values());

    V result;
    if (distinctValues.size() > 1) {
      throw new ParameterException("Ambiguous option: " + name
          + " matches " + results.keySet());
    } else if (distinctValues.size() == 1) {
      result = distinctValues.iterator().next();
    } else {
      result = null;
    }

    return result;
  }


}
