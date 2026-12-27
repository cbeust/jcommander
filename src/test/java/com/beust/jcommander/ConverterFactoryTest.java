/**
 * Copyright (C) 2010 the original author or authors.
 * See the notice.md file distributed with this work for additional
 * information regarding copyright ownership.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.beust.jcommander;

import com.beust.jcommander.args.Args1;
import com.beust.jcommander.args.ArgsConverterFactory;
import com.beust.jcommander.args.ArgsMainParameter1;
import com.beust.jcommander.args.ArgsMainParameter2;
import com.beust.jcommander.args.IHostPorts;

import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

/**
 * Test the converter factory feature.
 *
 * @author cbeust
 */
public class ConverterFactoryTest {
    private static final Map<Class, Class<? extends IStringConverter<?>>> MAP = Map.of(HostPort.class, HostPortConverter.class);

    private static final IStringConverterFactory CONVERTER_FACTORY = new IStringConverterFactory() {

        public Class<? extends IStringConverter<?>> getConverter(Class forType) {
            return MAP.get(forType);
        }

    };

    @Test
    public void parameterWithHostPortParameters() {
        ArgsConverterFactory a = new ArgsConverterFactory();
        JCommander jc = new JCommander(a);
        jc.addConverterFactory(CONVERTER_FACTORY);
        jc.parse("-hostport", "example.com:8080");

        assertThat(a.hostPort.host).isEqualTo("example.com");
        assertThat(a.hostPort.port.intValue()).isEqualTo(8080);
    }

    /**
     * Test that main parameters can be used with string converters,
     * either with a factory or from the annotation.
     */
    private void mainWithHostPortParameters(IStringConverterFactory f, IStringConverterInstanceFactory f2, IHostPorts a) {
        JCommander jc = new JCommander(a);
        if (f != null) jc.addConverterFactory(f);
        if (f2 != null) jc.addConverterInstanceFactory(f2);
        jc.parse("a.com:10", "b.com:20");
        assertThat(a.getHostPorts().getFirst().host).isEqualTo("a.com");
        assertThat(a.getHostPorts().getFirst().port.intValue()).isEqualTo(10);
        assertThat(a.getHostPorts().get(1).host).isEqualTo("b.com");
        assertThat(a.getHostPorts().get(1).port.intValue()).isEqualTo(20);
    }

    @Test
    public void mainWithoutFactory() {
        mainWithHostPortParameters(null, null, new ArgsMainParameter2());
    }

    @Test(expectedExceptions = RuntimeException.class)
    public void mainWithoutConverterWithoutFactory() {
        mainWithHostPortParameters(null, null, new ArgsMainParameter1());
    }

    @Test
    public void mainWithFactory() {
        mainWithHostPortParameters(CONVERTER_FACTORY, null, new ArgsMainParameter1());
    }

    @Test
    public void mainWithInstanceFactory() {
        mainWithHostPortParameters(null, new IStringConverterInstanceFactory() {
            @Override
            public IStringConverter<?> getConverterInstance(Parameter parameter, Class<?> forType, String optionName) {
                return HostPort.class.equals(forType) ? new HostPortConverter() : null;
            }
        }, new ArgsMainParameter1());
    }

    /**
     * Scalar (non-List) main parameters must also honor converter instance factories.
     * https://github.com/cbeust/jcommander/issues/538
     */
    private void singleMainWithHostPort(IStringConverterFactory f, IStringConverterInstanceFactory f2) {
        class Args {
            @Parameter
            public HostPort hostPort;
        }
        Args a = new Args();
        JCommander jc = new JCommander(a);
        if (f != null) jc.addConverterFactory(f);
        if (f2 != null) jc.addConverterInstanceFactory(f2);
        jc.parse("example.com:8080");
        assertThat(a.hostPort.host).isEqualTo("example.com");
        assertThat(a.hostPort.port.intValue()).isEqualTo(8080);
    }

    @Test
    public void singleMainWithFactory() {
        singleMainWithHostPort(CONVERTER_FACTORY, null);
    }

    @Test
    public void singleMainWithInstanceFactory() {
        singleMainWithHostPort(null, new IStringConverterInstanceFactory() {
            @Override
            public IStringConverter<?> getConverterInstance(Parameter parameter, Class<?> forType, String optionName) {
                return HostPort.class.equals(forType) ? new HostPortConverter() : null;
            }
        });
    }

    @Test(expectedExceptions = RuntimeException.class)
    public void singleMainWithoutConverterWithoutFactory() {
        class Args {
            @Parameter
            public HostPort hostPort;
        }
        JCommander jc = new JCommander(new Args());
        jc.parse("example.com:8080");
    }

    @Test
    public void mainWithSubcommand() throws Exception {
        final Args1 a = new Args1();
        final JCommander jc = new JCommander(a);

        jc.addConverterInstanceFactory(new IStringConverterInstanceFactory() {
            @Override
            public IStringConverter<?> getConverterInstance(Parameter parameter, Class<?> forType, String optionName) {
                return Integer.class.equals(forType)
                        ? new IStringConverter<Integer>() {
                    @Override
                    public Integer convert(String value) {
                        return Integer.parseInt(value) + 100;
                    }
                }
                        : null;
            }
        });

        jc.addCommand("foo", new ArgsConverterFactory());
        jc.parse("-verbose", "42");
        assertThat(a.verbose.intValue()).isEqualTo(142);
    }
}

