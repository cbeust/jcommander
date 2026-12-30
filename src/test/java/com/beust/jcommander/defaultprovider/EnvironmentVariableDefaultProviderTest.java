/**
 * Copyright (C) 2019 the original author or authors.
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

package com.beust.jcommander.defaultprovider;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.function.Function;

import org.testng.annotations.Test;

import com.beust.jcommander.IDefaultProvider;

public final class EnvironmentVariableDefaultProviderTest {

    @Test
    public void shouldNotMatchPrefixOfLongerOption() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--foobar 123 --foo-bar 456 /foobar 789");

        assertThat(provider.getDefaultValueFor("--foo")).isNull();
        assertThat(provider.getDefaultValueFor("/foo")).isNull();
        assertThat(provider.getDefaultValueFor("--foobar")).isEqualTo("123");
        assertThat(provider.getDefaultValueFor("--foo-bar")).isEqualTo("456");
        assertThat(provider.getDefaultValueFor("/foobar")).isEqualTo("789");
    }

    @Test
    public void shouldMatchExactOptionBeforeLongerOption() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-",
                name -> "--foo 'first value' --foobar second");

        assertThat(provider.getDefaultValueFor("--foo")).isEqualTo("first value");
        assertThat(provider.getDefaultValueFor("--foobar")).isEqualTo("second");
    }

    @Test
    public void shouldKeepPrefixCharactersInsideUnquotedValue() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--host my-server --file conf/app.yml --flag");

        assertThat(provider.getDefaultValueFor("--host")).isEqualTo("my-server");
        assertThat(provider.getDefaultValueFor("--file")).isEqualTo("conf/app.yml");
        assertThat(provider.getDefaultValueFor("--flag")).isEqualTo("true");
    }

    @Test
    public void shouldMatchFlagAtEndOfInput() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-",
                name -> "--foobar value --foo");

        assertThat(provider.getDefaultValueFor("--foo")).isEqualTo("true");
    }

	@Test
	public final void shouldParseEnvironmentVariable() {
        // given
		final Function<String, String> variableResolver = name -> "--some-option --simple-value ABC --quoted-value 'A BC' --double-quoted-value \"AB C\"";
		final IDefaultProvider defaultProvider = new EnvironmentVariableDefaultProvider(null, "-", variableResolver);

		// when
		final String nonExistentValue = defaultProvider.getDefaultValueFor("--non-existent-option");
		final String someOption = defaultProvider.getDefaultValueFor("--some-option");
		final String simpleValue = defaultProvider.getDefaultValueFor("--simple-value");
		final String quotedValue = defaultProvider.getDefaultValueFor("--quoted-value");
		final String doubleQuotedValue = defaultProvider.getDefaultValueFor("--double-quoted-value");

		// then
		assertThat(nonExistentValue).isNull();
		assertThat(someOption).isEqualTo("true");
		assertThat(simpleValue).isEqualTo("ABC");
		assertThat(quotedValue).isEqualTo("A BC");
		assertThat(doubleQuotedValue).isEqualTo("AB C");
	}

    @Test
    public void shouldTreatOptionPrefixesAsLiteralCharacters() {
        IDefaultProvider dashLast = new EnvironmentVariableDefaultProvider(null, "/-",
                name -> "--foo bar /baz qux");

        assertThat(dashLast.getDefaultValueFor("--foo")).isEqualTo("bar");
        assertThat(dashLast.getDefaultValueFor("/baz")).isEqualTo("qux");

        IDefaultProvider dashInMiddle = new EnvironmentVariableDefaultProvider(null, "+-/",
                name -> "--dir .config +flag");

        assertThat(dashInMiddle.getDefaultValueFor("--dir")).isEqualTo(".config");
        assertThat(dashInMiddle.getDefaultValueFor("+flag")).isEqualTo("true");
    }

    @Test
    public void shouldIgnoreOptionsInsideQuotedValues() {
        IDefaultProvider singleQuoted = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--message 'hello --verbose world'");

        assertThat(singleQuoted.getDefaultValueFor("--message")).isEqualTo("hello --verbose world");
        assertThat(singleQuoted.getDefaultValueFor("--verbose")).isNull();

        IDefaultProvider doubleQuoted = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--mode normal --text \"say --mode hidden\"");

        assertThat(doubleQuoted.getDefaultValueFor("--mode")).isEqualTo("normal");
        assertThat(doubleQuoted.getDefaultValueFor("--text")).isEqualTo("say --mode hidden");
    }

    @Test
    public void shouldMatchLastActualOptionOccurrenceOutsideQuotes() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--mode normal --text \"say --mode hidden\" --mode last");

        assertThat(provider.getDefaultValueFor("--mode")).isEqualTo("last");
    }

    @Test
    public void shouldTreatQuotedOptionNameAsValue() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--label '--verbose' --flag");

        assertThat(provider.getDefaultValueFor("--label")).isEqualTo("--verbose");
        assertThat(provider.getDefaultValueFor("--verbose")).isNull();
        assertThat(provider.getDefaultValueFor("--flag")).isEqualTo("true");
    }

    @Test
    public void shouldPreserveQuotedEmptyValues() {
        IDefaultProvider singleQuoted = new EnvironmentVariableDefaultProvider(null, "-",
                name -> "--empty '' --next value");

        assertThat(singleQuoted.getDefaultValueFor("--empty")).isEqualTo("");
        assertThat(singleQuoted.getDefaultValueFor("--next")).isEqualTo("value");

        IDefaultProvider doubleQuoted = new EnvironmentVariableDefaultProvider(null, "-",
                name -> "--empty \"\"");

        assertThat(doubleQuoted.getDefaultValueFor("--empty")).isEqualTo("");
    }

    @Test
    public void shouldHandleMultipleAdjacentFlags() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--foo --bar /baz");

        assertThat(provider.getDefaultValueFor("--foo")).isEqualTo("true");
        assertThat(provider.getDefaultValueFor("--bar")).isEqualTo("true");
        assertThat(provider.getDefaultValueFor("/baz")).isEqualTo("true");
    }

    @Test
    public void shouldKeepCustomPrefixInsideQuotedValue() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "+-",
                name -> "--value '+flag' +flag");

        assertThat(provider.getDefaultValueFor("--value")).isEqualTo("+flag");
        assertThat(provider.getDefaultValueFor("+flag")).isEqualTo("true");
    }

    @Test
    public void shouldPreserveLegacyBehaviorForAdjacentSuffixAfterClosingQuote() {
        IDefaultProvider suffixAfterQuote = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--a 'x y'z --b next");

        assertThat(suffixAfterQuote.getDefaultValueFor("--a")).isEqualTo("x y");
        assertThat(suffixAfterQuote.getDefaultValueFor("--b")).isEqualTo("next");

        IDefaultProvider optionAttachedToQuote = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--a 'hello'--b next");

        assertThat(optionAttachedToQuote.getDefaultValueFor("--a")).isEqualTo("hello");
        assertThat(optionAttachedToQuote.getDefaultValueFor("--b")).isNull();
    }

    @Test
    public void shouldPreserveLegacyBehaviorForUnclosedQuote() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-/",
                name -> "--a 'x y --b next");

        assertThat(provider.getDefaultValueFor("--a")).isEqualTo("x");
        assertThat(provider.getDefaultValueFor("--b")).isEqualTo("next");
    }

    @Test
    public void shouldTreatQuotedEmptyValueBeforeNextOptionAsEmpty() {
        IDefaultProvider provider = new EnvironmentVariableDefaultProvider(null, "-",
                name -> "--a '' --b next");

        assertThat(provider.getDefaultValueFor("--a")).isEqualTo("");
        assertThat(provider.getDefaultValueFor("--b")).isEqualTo("next");
    }

    @Test
    public void shouldReturnUnquotedValueWhenOptionPrefixesIsEmpty() {
        IDefaultProvider emptyPrefixes = new EnvironmentVariableDefaultProvider(null, "",
                name -> "--a value");

        assertThat(emptyPrefixes.getDefaultValueFor("--a")).isEqualTo("value");
    }

}
