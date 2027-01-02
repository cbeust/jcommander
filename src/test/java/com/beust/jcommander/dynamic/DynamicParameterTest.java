package com.beust.jcommander.dynamic;

import com.beust.jcommander.DynamicParameter;
import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;
import com.beust.jcommander.ParameterDescription;
import com.beust.jcommander.ParameterException;
import com.beust.jcommander.internal.Maps;
import org.testng.annotations.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentNavigableMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@Test
public class DynamicParameterTest {

  @Test(expectedExceptions = ParameterException.class)
  public void nonMapShouldThrow() {
    new JCommander(new DSimpleBad()).parse("-D", "a=b", "-D", "c=d");
  }

  @Test(expectedExceptions = ParameterException.class)
  public void wrongSeparatorShouldThrow() {
    DSimple ds = new DSimple();
    new JCommander(ds).parse("-D", "a:b", "-D", "c=d");
  }

  private void simple(String... parameters) {
    DSimple ds = new DSimple();
    new JCommander(ds).parse(parameters);
    assertThat(ds.params).isEqualTo(Maps.newHashMap("a", "b", "c", "d"));
  }

  public void descriptionsExposeOpaqueKeysAndPublicValuesForOptionsAndDynamicParameters()
      throws NoSuchMethodException {
    class Args {
      @Parameter(names = {"-n", "--name"})
      String name;

      @DynamicParameter(names = "-D")
      Map<String, String> properties = new HashMap<>();
    }

    JCommander jc = new JCommander(new Args());
    jc.parse("-n", "example", "-Dkey=value");

    ParameterizedType returnType = (ParameterizedType) JCommander.class
        .getMethod("getDescriptions").getGenericReturnType();
    assertThat(returnType.getRawType()).isEqualTo(Map.class);
    assertThat(returnType.getActualTypeArguments()[1]).isEqualTo(ParameterDescription.class);
    assertThat(returnType.getActualTypeArguments()[0]).isInstanceOf(WildcardType.class);
    WildcardType keyType = (WildcardType) returnType.getActualTypeArguments()[0];
    assertThat(keyType.getUpperBounds()).containsExactly(Object.class);
    assertThat(keyType.getLowerBounds()).isEmpty();

    Map<?, ParameterDescription> descriptions = jc.getDescriptions();
    assertThat(descriptions).hasSize(3);
    assertThat(descriptions.keySet().stream().map(key -> key.toString()).count()).isEqualTo(3);

    ParameterDescription optionDescription = descriptions.values().stream()
        .filter(description -> description.getNames().contains("-n"))
        .findFirst()
        .orElseThrow();
    assertThat(optionDescription.getNames()).contains("-n").contains("--name");
    assertThat(optionDescription.isDynamicParameter()).isFalse();
    assertThat(descriptions.values().stream()
        .filter(description -> description == optionDescription)
        .count()).isEqualTo(2);

    ParameterDescription dynamicDescription = descriptions.values().stream()
        .filter(ParameterDescription::isDynamicParameter)
        .findFirst()
        .orElseThrow();
    assertThat(dynamicDescription.getNames()).isEqualTo("-D");
    assertThat(dynamicDescription).isNotSameAs(optionDescription);
    assertThat(descriptions.values().stream()
        .filter(description -> description == dynamicDescription)
        .count()).isEqualTo(1);
  }

  public void simpleWithSpaces() {
    simple("-D", "a=b", "-D", "c=d");
  }

  public void simpleWithoutSpaces() {
    simple("-Da=b", "-Dc=d");
  }

  public void caseInsensitiveDynamicOptionsWithAndWithoutSpaces() {
    class Args {
      @DynamicParameter(names = {"-D", "--Define"})
      Map<String, String> params = new HashMap<>();
    }
    for (String[] parameters : new String[][] {
        {"-d", "KeY=VaL=Rest", "--dEFine", "Alias=MiXeD"},
        {"-dKeY=VaL=Rest", "--dEFineAlias=MiXeD"}
    }) {
      Args args = new Args();
      JCommander jc = new JCommander(args);
      jc.setCaseSensitiveOptions(false);
      jc.parse(parameters);
      assertThat(args.params).isEqualTo(Map.of("KeY", "VaL=Rest", "Alias", "MiXeD"));
    }
  }

  public void dynamicOptionsRemainCaseSensitiveByDefault() {
    DSimple args = new DSimple();
    assertThatThrownBy(() -> new JCommander(args).parse("-dKeY=VaL"))
        .isInstanceOf(ParameterException.class);
    assertThat(args.params).isEmpty();
  }

  public void caseInsensitiveDynamicOptionsPreserveTheOriginalPrefixLength() {
    // Names whose lowercase form has a different length than the original, so the
    // compact form can't be split at the declared name's length:
    //   \u0130 (capital I with dot above) lowercases to "i" + \u0307 (combining dot above),
    //   i.e. one char becomes two. "-\u0130" must match "-i\u0307Long" and vice versa.
    //   \u03a3 (capital sigma) lowercases to \u03c3 on its own but to the final sigma \u03c2
    //   at the end of a word, so "--\u039f\u03a3" only matches "--\u03bf\u03c2" when the
    //   prefix is lowercased as a whole rather than character by character.
    class Args {
      @DynamicParameter(names = {"-\u0130", "--i\u0307", "--\u03bf\u03c2"})
      Map<String, String> params = new HashMap<>();
    }
    for (String[] parameters : new String[][] {
        {"-i\u0307", "Long=VoL", "--\u0130", "Short=VaL", "--\u039f\u03a3", "Sigma=MiXeD"},
        {"-i\u0307Long=VoL", "--\u0130Short=VaL", "--\u039f\u03a3Sigma=MiXeD"}
    }) {
      Args args = new Args();
      JCommander jc = new JCommander(args);
      jc.setCaseSensitiveOptions(false);
      jc.parse(parameters);
      assertThat(args.params).isEqualTo(Map.of("Long", "VoL", "Short", "VaL", "Sigma", "MiXeD"));
    }
  }

  private static class RequiredAttributes {
    @DynamicParameter(names = {"-t", "--attribute"}, required = true)
    private Map<String, String> attributes;
  }

  public void initializesMapOnFirstAssignment() {
    RequiredAttributes args = new RequiredAttributes();
    JCommander jc = new JCommander(args);
    StringBuilder usage = new StringBuilder();
    jc.getUsageFormatter().usage(usage);
    assertThat(args.attributes).isNull();
    assertThat(usage.toString()).contains("Syntax: -tkey=value");
    assertThat(usage.toString()).doesNotContain("Default: {}");

    jc.parse("-tfirst=one", "--attribute", "second=two", "-tfirst=updated");
    assertThat(args.attributes).isExactlyInstanceOf(HashMap.class);
    assertThat(args.attributes).isEqualTo(Map.of("first", "updated", "second", "two"));
  }

  public void omittedRequiredMapStaysNull() {
    RequiredAttributes args = new RequiredAttributes();
    assertThatThrownBy(() -> new JCommander(args).parse()).isInstanceOf(ParameterException.class);
    assertThat(args.attributes).isNull();
  }

  public void initializesSortedAndConcurrentMaps() {
    class Args {
      @DynamicParameter(names = "-s")
      private SortedMap<String, String> sorted;
      @DynamicParameter(names = "-c")
      private ConcurrentMap<String, String> concurrent;
      @DynamicParameter(names = "-n")
      private ConcurrentNavigableMap<String, String> navigable;
    }
    Args args = new Args();
    new JCommander(args).parse("-sz=last", "-sa=first", "-ckey=value", "-nkey=value");
    assertThat(args.sorted.firstKey()).isEqualTo("a");
    assertThat(args.sorted.lastKey()).isEqualTo("z");
    assertThat(args.concurrent).containsEntry("key", "value");
    assertThat(args.navigable).containsEntry("key", "value");
  }

  public void initializesConcreteMapsAndPreservesExistingInstances() {
    class Args {
      @DynamicParameter(names = "-m")
      private HashMap<String, String> map;
      @DynamicParameter(names = "-t")
      private TreeMap<String, String> tree;
      @DynamicParameter(names = "-h")
      private Hashtable<String, String> table;
    }
    Args args = new Args();
    new JCommander(args).parse("-mkey=value", "-tfirst=one", "-hkey=value");
    assertThat(args.map).isExactlyInstanceOf(HashMap.class);
    assertThat(args.map).containsEntry("key", "value");
    assertThat(args.table).containsEntry("key", "value");
    TreeMap<String, String> original = args.tree;
    new JCommander(args).parse("-tsecond=two");
    assertThat(args.tree).isSameAs(original);
    assertThat(args.tree).isEqualTo(Map.of("first", "one", "second", "two"));
  }

  private interface CustomMap extends Map<String, String> {}

  public void unsupportedMapRequiresExplicitInitialization() {
    class Args {
      @DynamicParameter(names = "-t")
      private CustomMap attributes;
    }
    Args args = new Args();
    ParameterException error = catchThrowableOfType(ParameterException.class,
        () -> new JCommander(args).parse("-tkey=value"));
    assertThat(error).hasMessageContaining("attributes");
    assertThat(error).hasMessageContaining("CustomMap");
    assertThat(args.attributes).isNull();
  }

  public void usage() {
    DSimple ds = new DSimple();
    JCommander jc = JCommander.newBuilder()
            .addObject(ds)
            .build();
    jc.getUsageFormatter().usage(new StringBuilder());
  }

  public void differentAssignment() {
    DSimple ds = new DSimple();
    new JCommander(ds).parse("-D", "a=b", "-A", "c@d");
    assertThat(ds.params).isEqualTo(Maps.newHashMap("a", "b"));
    assertThat(ds.params2).isEqualTo(Maps.newHashMap("c", "d"));
  }

  @Test
  public void assignmentLongerThanOneCharacter() {
    class Args {
      @DynamicParameter(names = "-D", assignment = "::")
      Map<String, String> params = new HashMap<>();
    }
    Args args = new Args();
    new JCommander(args).parse("-D", "a::b", "-Dc::d", "-De::f::g");
    assertThat(args.params).isEqualTo(Map.of("a", "b", "c", "d", "e", "f::g"));
  }

  @Test(enabled = false)
  public static void main(String[] args) {
    DynamicParameterTest dpt = new DynamicParameterTest();
    dpt.simpleWithSpaces();
  }

  @Test
  public void shouldNotBreakSimilarParameter() {
    ShadowingParameter shadowingParameter = new ShadowingParameter();
    new JCommander(shadowingParameter).parse("-abc", "abc", "-ab", "a=b");
    assertThat(shadowingParameter.abc).isEqualTo("abc");
    assertThat(shadowingParameter.ab).containsEntry("a", "b");
  }
}
