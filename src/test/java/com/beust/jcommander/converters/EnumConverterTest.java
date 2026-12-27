/**
 * Copyright (C) 2024 the original author or authors.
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

import com.beust.jcommander.LocaleTestHelper;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

@Test
public class EnumConverterTest {
    private static final EnumConverter<Season> SEASON_ENUM_CONVERTER = new EnumConverter<>("", Season.class);
    
    private static final EnumConverter<Resolution> RESOLUTION_ENUM_CONVERTER = new EnumConverter<>("", Resolution.class);
    
    @Test
    public void testMatch() {
        assertThat(Season.AUTUMN).isEqualTo(SEASON_ENUM_CONVERTER.convert("AUTUMN"));
    }
    
    @Test
    public void testMatchLowerCase() {
        assertThat(Season.AUTUMN).isEqualTo(SEASON_ENUM_CONVERTER.convert("autumn"));
    }
    
    @Test
    public void testMatchWithToString() {
        assertThat(Resolution.R_4K).isEqualTo(RESOLUTION_ENUM_CONVERTER.convert("4k"));
        assertThat(Resolution.R_1080P).isEqualTo(RESOLUTION_ENUM_CONVERTER.convert("1080P"));
    }
    
    @Test
    public void testNoMatch() {
        assertThatThrownBy(() -> SEASON_ENUM_CONVERTER.convert("XXX"));
        assertThatThrownBy(() -> RESOLUTION_ENUM_CONVERTER.convert("XXX"));
    }
    
    @DataProvider(name = "turkishLocaleValues")
    public Object[][] turkishLocaleValues() {
        return new Object[][] {
            {SEASON_ENUM_CONVERTER, "winter", Season.WINTER},
            {SEASON_ENUM_CONVERTER, "WiNtEr", Season.WINTER},
            {RESOLUTION_ENUM_CONVERTER, "1080i", Resolution.R_1080I}
        };
    }

    @Test(dataProvider = "turkishLocaleValues")
    public void testMatchWithTurkishDefaultLocale(EnumConverter<?> converter, String value, Enum<?> expected) {
        LocaleTestHelper.withDefaultLocale(Locale.forLanguageTag("tr-TR"),
                () -> assertThat(converter.convert(value)).isEqualTo(expected));
    }

    private enum Season {
        SPRING,
        SUMMER,
        AUTUMN,
        WINTER
    }
    
    private enum Resolution {
        R_4K, // can not start with a number
        R_1080P,
        R_1080I,
        R_480P;

        @Override
        public String toString() {
            return name().substring(2); // removes the prefix for user-friendly reading
        }
    }
}
