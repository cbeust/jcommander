package com.beust.jcommander.dynamic;

import com.beust.jcommander.DynamicParameter;
import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;
import com.beust.jcommander.ParameterDescription;
import com.beust.jcommander.ParameterException;
import com.beust.jcommander.StringKey;
import com.beust.jcommander.internal.Maps;
import org.testng.annotations.Test;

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

  public void descriptionsExposePublicKeysForOptionsAndDynamicParameters() {
    class Args {
      @Parameter(names = {"-n", "--name"})
      String name;

      @DynamicParameter(names = "-D")
      Map<String, String> properties = new HashMap<>();
    }

    JCommander jc = new JCommander(new Args());
    jc.parse("-n", "example", "-Dkey=value");

    Map<StringKey, ParameterDescription> descriptions = jc.getDescriptions();
    assertThat(descriptions.keySet()).extracting(StringKey::getName)
        .containsExactlyInAnyOrder("-n", "--name", "-D");
    assertThat(descriptions.get(new StringKey("--name")))
        .isSameAs(descriptions.get(new StringKey("-n")));
    assertThat(descriptions.get(new StringKey("-D")).isDynamicParameter()).isTrue();
  }

  public void simpleWithSpaces() {
    simple("-D", "a=b", "-D", "c=d");
  }

  public void simpleWithoutSpaces() {
    simple("-Da=b", "-Dc=d");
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
