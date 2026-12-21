//
// Copyright 2026 Charles W. Rapp
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
//

package org.efs.net.codec;

import java.io.File;
import java.lang.annotation.Annotation;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import org.agrona.MutableDirectBuffer;
import org.agrona.concurrent.UnsafeBuffer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.decimal4j.api.Decimal;
import org.decimal4j.immutable.Decimal2f;
import org.efs.event.annotation.EfsStringInfo;
import org.efs.net.EfsEventHeader;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.number.BigDecimalCodec;
import org.efs.net.codec.number.BigIntegerCodec;
import org.efs.net.codec.number.Decimal4jCodec;
import org.efs.net.codec.time.DurationCodec;
import org.efs.net.codec.time.InstantCodec;
import org.efs.net.codec.time.LocalDateCodec;
import org.efs.net.codec.time.LocalDateTimeCodec;
import org.efs.net.codec.time.LocalTimeCodec;
import org.efs.net.codec.time.MonthDayCodec;
import org.efs.net.codec.time.OffsetDateTimeCodec;
import org.efs.net.codec.time.OffsetTimeCodec;
import org.efs.net.codec.time.PeriodCodec;
import org.efs.net.codec.time.YearCodec;
import org.efs.net.codec.time.YearMonthCodec;
import org.efs.net.codec.time.ZoneIdCodec;
import org.efs.net.codec.time.ZoneOffsetCodec;
import org.efs.net.codec.time.ZonedDateTimeCodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Exercises encoding, decoding or support Java data types.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

// Yes, this class does contain *nested* tests.
@SuppressWarnings({"java:S2187"})
public final class CodecTest
{
//---------------------------------------------------------------
// Member enums.
//

    private enum TestState
    {
        READY,
        RUNNING,
        COMPLETE
    } // end of enum TestState

//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Use this {@value} byte buffer size for success tests.
     */
    private static final int BUFFER_SIZE = 1_024;

    /**
     * Used this {@value} byte buffer size buffer overflow,
     * underflow tests.
     */
    private static final int SMALL_BUFFER_SIZE = 1;

    //-----------------------------------------------------------
    // Statics.
    //

    private static final StringCodec sStringCodec =
        StringCodec.getCodec(
            StringCodec.DEFAULT_CHARSET,
            StringCodec.DEFAULT_MAX_ALLOWED_SIZE);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Nested
    public final class SuccessfulCodecTests
    {
        @Test
        public void testArrayCodec()
        {
            final ArrayCodec<String, StringCodec> codec =
                ArrayCodec.getCodec(String.class, sStringCodec);
            final String[] valueIn = new String[] {"alpha", "beta"};
            final String[] valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).containsExactly(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(valueIn.getClass());
        } // end of testArrayCodec()

        @Test
        public void testListCodec()
        {
            final List<String> valueIn =
                List.of("alpha", "beta");
            final ListCodec<String, StringCodec> codec =
                ListCodec.getCodec(sStringCodec, valueIn.size());
            final List<String> valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).containsExactlyElementsOf(valueIn);
            assertThat(codec.encodedClass()).isEqualTo(List.class);
            assertThatThrownBy(() -> valueOut.add("gamma"))
                .isInstanceOf(UnsupportedOperationException.class);
        } // end of testListCodec()

        @Test
        public void testEmptyListCodec()
        {
            final List<String> valueOut =
                encodeAndDecode(
                    ListCodec.getCodec(sStringCodec),
                    List.of());

            assertThat(valueOut).isEmpty();
        } // end of testEmptyListCodec()

        @Test
        public void testBigDecimalCodec()
        {
            final BigDecimal valueIn = new BigDecimal("12345.6789");
            final BigDecimalCodec codec = BigDecimalCodec.getCodec();
            final BigDecimal valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);

            // Because BigDecimal is not an efs event,
            // BigDecimalCodec does implement eventId() and
            // eventVersion() methods and defaults to returning zero.
            assertThat(codec.eventId()).isZero();
            assertThat(codec.eventVersion()).isZero();
            assertThat(codec.encodedClass())
                .isEqualTo(BigDecimal.class);
        } // end of testBigDecimalCodec()

        @Test
        public void testBigIntegerCodec()
        {
            final BigIntegerCodec codec =
                BigIntegerCodec.getCodec();
            final BigInteger valueIn =
                new BigInteger("12345678901234567890");
            final BigInteger valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(BigInteger.class);
        } // end of testBigIntegerCodec()

        @Test
        public void testClassCodecObject()
        {
            final ClassLoader systemLoader =
                ClassLoader.getSystemClassLoader();
            final Class<?> valueIn = String.class;
            final ClassCodec codec = ClassCodec.getCodec();
            final Class<?> valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(Class.class);
            assertThat(codec.classLoader())
                .isSameAs(systemLoader);
        } // end of testClassCodecObject()

        @Test
        public void testClassCodecPrimitive()
        {
            final Class<?> valueIn = int.class;
            final ClassCodec codec = ClassCodec.getCodec();
            final Class<?> valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
        } // end of testClassCodecPrimitive()

        @Test
        public void testClassCodecObjectArray()
        {
            final String[] s = { "a", "b", "c" };
            final Class<?> valueIn = s.getClass();
            final ClassCodec codec = ClassCodec.getCodec();
            final Class<?> valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
        } // end of testClassCodecObjectArray()

        @Test
        public void testClassCodecPrimitiveArray()
            throws ClassNotFoundException
        {
            final int[] n = { 1, 2, 3 };
            final Class<?> valueIn = n.getClass();
            final ClassCodec codec = ClassCodec.getCodec();
            final Class<?> valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
        } // end of testClassCodecArray()

        @Test
        @SuppressWarnings ("unchecked")
        public void testDecimal4jCodec()
        {
            final Decimal4jCodec<Decimal2f> codec =
                (Decimal4jCodec<Decimal2f>)
                    Decimal4jCodec.getCodec();
            final Decimal2f valueIn =
                Decimal2f.valueOfUnscaled(1234L, 2);
            final Decimal2f valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(Decimal.class);
        } // end of testDecimal4jCodec()

        @Test
        public void testDurationCodec()
        {
            final DurationCodec codec = DurationCodec.getCodec();
            final Duration valueIn =
                Duration.ofSeconds(123, 456_789_000);
            final Duration valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(Duration.class);
        } // end of testDurationCodec()

        @Test
        public void testEfsEventHeaderCodec()
        {
            final EfsEventHeaderCodec codec =
                EfsEventHeaderCodec.getCodec();
            final EfsEventHeader valueIn =
                new EfsEventHeader(123L, 42L);
            final EfsEventHeader valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(valueOut.hashCode())
                .isEqualTo(valueIn.hashCode());
            assertThat(valueOut.toString())
                .isEqualTo(valueIn.toString());
            assertThat(codec.encodedClass())
                .isEqualTo(EfsEventHeader.class);
        } // end of testEfsEventHeaderCodec()

        @Test
        public void testEnumCodec()
        {
            final EnumCodec<TestState> codec =
                EnumCodec.getCodec(TestState.class);
            final TestState valueIn = TestState.RUNNING;
            final TestState valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(TestState.class);
        } // end of testEnumCodec()

        @Test
        public void testFileCodec()
        {
            final FileCodec codec = FileCodec.getCodec();
            final File valueIn = new File("test/data/example.txt");
            final File valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(File.class);
        } // end of testFileCodec()

        @Test
        public void testInstantCodec()
        {
            final InstantCodec codec = InstantCodec.getCodec();
            final Instant valueIn =
                Instant.parse("2024-06-07T08:09:10.123456789Z");
            final Instant valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(Instant.class);
        } // end of testInstantCodec()

        @Test
        public void testLocalDateCodec()
        {
            final LocalDateCodec codec =
                LocalDateCodec.getCodec();
            final LocalDate valueIn = LocalDate.of(2024, 6, 7);
            final LocalDate valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(LocalDate.class);
        } // end of testLocalDateCodec()

        @Test
        public void testLocalDateTimeCodec()
        {
            final LocalDateTimeCodec codec =
                LocalDateTimeCodec.getCodec();
            final LocalDateTime valueIn =
                LocalDateTime.of(2024, 6, 7, 8, 9, 10, 123_456_789);
            final LocalDateTime valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(LocalDateTime.class);
        } // end of testLocalDateTimeCodec()

        @Test
        public void testLocalTimeCodec()
        {
            final LocalTimeCodec codec =
                LocalTimeCodec.getCodec();
            final LocalTime valueIn =
                LocalTime.of(8, 9, 10, 123_456_789);
            final LocalTime valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(LocalTime.class);
        } // end of testLocalTimeCodec()

        @Test
        public void testMonthDayCodec()
        {
            final MonthDayCodec codec = MonthDayCodec.getCodec();
            final MonthDay valueIn = MonthDay.of(6, 7);
            final MonthDay valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(MonthDay.class);
        } // end of testMonthDayCodec()

        @Test
        public void testOffsetDateTimeCodec()
        {
            final OffsetDateTimeCodec codec =
                OffsetDateTimeCodec.getCodec();
            final ZoneOffset zoneOffset =
                ZoneOffset.ofHoursMinutes(5, 30);
            final OffsetDateTime valueIn =
                OffsetDateTime.of(2024,
                                 6,
                                 7,
                                 8,
                                 9,
                                 10,
                                 123_456_789,
                                 zoneOffset);
            final OffsetDateTime valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(OffsetDateTime.class);
        } // end of testOffsetDateTimeCodec()

        @Test
        public void testOffsetTimeCodec()
        {
            final OffsetTimeCodec codec =
                OffsetTimeCodec.getCodec();
            final ZoneOffset zoneOffset =
                ZoneOffset.ofHoursMinutes(-4, 0);
            final OffsetTime valueIn =
                OffsetTime.of(8,
                              9,
                              10,
                              123_456_789,
                              zoneOffset);
            final OffsetTime valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(OffsetTime.class);
        } // end of testOffsetTimeCodec()

        @Test
        public void testPeriodCodec()
        {
            final PeriodCodec codec = PeriodCodec.getCodec();
            final Period valueIn = Period.of(2, 3, 5);
            final Period valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(Period.class);
        } // end of testPeriodCodec()

        @Test
        public void testStringCodec()
        {
            final String valueIn = "codec round-trip";
            final String valueOut =
                encodeAndDecode(sStringCodec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(sStringCodec.encodedClass())
                .isEqualTo(String.class);
        } // end of testStringCodec()

        @Test
        public void testStringCodecInfo()
        {
            final String charsetName = "UTF-16";
            final int maxSize = 64;
            final EfsStringInfo info =
                generateStringInfo(charsetName, maxSize);
            final StringCodec codec =
                StringCodec.getCodec(info);
            final String valueIn = "codec round-trip";
            final String valueOut =
                encodeAndDecode(sStringCodec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
        } // end of testStringCodecInfo()

        @Test
        public void testURICodec()
        {
            final URICodec codec = URICodec.getCodec();
            final URI valueIn =
                URI.create("https://example.com/path?q=value");
            final URI valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(URI.class);
        } // end of testURICodec()

        @Test
        public void testUUIDCodec()
        {
            final UUIDCodec codec = UUIDCodec.getCodec();
            final UUID valueIn =
                UUID.fromString(
                    "123e4567-e89b-12d3-a456-426614174000");
            final UUID valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(UUID.class);
        } // end of testUUIDCodec()

        @Test
        public void testYearCodec()
        {
            final YearCodec codec = YearCodec.getCodec();
            final Year valueIn = Year.of(2024);
            final Year valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(Year.class);
        } // end of testYearCodec()

        @Test
        public void testYearMonthCodec()
        {
            final YearMonthCodec codec =
                YearMonthCodec.getCodec();
            final YearMonth valueIn = YearMonth.of(2024, 6);
            final YearMonth valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(YearMonth.class);
        } // end of testYearMonthCodec()

        @Test
        public void testZoneIdCodec()
        {
            final ZoneIdCodec codec = ZoneIdCodec.getCodec();
            final ZoneId valueIn = ZoneId.of("Europe/Paris");
            final ZoneId valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(ZoneId.class);
        } // end of testZoneIdCodec()

        @Test
        public void testZoneOffsetCodec()
        {
            final ZoneOffsetCodec codec =
                ZoneOffsetCodec.getCodec();
            final ZoneOffset valueIn =
                ZoneOffset.ofHoursMinutes(5, 30);
            final ZoneOffset valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(ZoneOffset.class);
        } // end of testZoneOffsetCodec()

        @Test
        public void testZonedDateTimeCodec()
        {
            final ZonedDateTimeCodec codec =
                ZonedDateTimeCodec.getCodec();
            final ZoneId zoneId = ZoneId.of("Europe/Paris");
            final ZonedDateTime valueIn =
                ZonedDateTime.of(2024,
                                 6,
                                 7,
                                 8,
                                 9,
                                 10,
                                 123_456_789,
                                 zoneId);
            final ZonedDateTime valueOut =
                encodeAndDecode(codec, valueIn);

            assertThat(valueOut).isEqualTo(valueIn);
            assertThat(codec.encodedClass())
                .isEqualTo(ZonedDateTime.class);
        } // end of testZonedDateTimeCodec()

        //
        // end of JUnit Tests.
        //-----------------------------------------------------------
    } // end of class SuccessfulCodecTests

    @Nested
    public final class EfsEventHeaderValidationFailures
    {
        @Test
        public void testEfsEventHeaderCtorInvalidEventId()
        {
            final long eventId = 0L;
            final long eventVersion = 0x010203L;

            assertThatThrownBy(
                () -> new EfsEventHeader(eventId, eventVersion))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsEventHeader.INVALID_EVENT_ID);
        } // end of testEfsEventHeaderCtorInvalidEventId()

        @Test
        public void testEfsEventHeaderCtorInvalidEventVersion()
        {
            final long eventId = 2001L;
            final long eventVersion = 0;

            assertThatThrownBy(
                () -> new EfsEventHeader(eventId, eventVersion))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsEventHeader.INVALID_EVENT_VERSION);
        } // end of testEfsEventHeaderCtorInvalidEventVersion()

        @Test
        public void testInvalidStringCodecNullCharset()
        {
            final Charset charset = null;
            final int maxSize = 32;

            assertThatThrownBy(
                () -> StringCodec.getCodec(charset, maxSize))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(StringCodec.NULL_CHARSET);
        } // end of testInvalidStringCodecNullCharset()

        @Test
        public void testInvalidStringCodecZeroMaxSize()
        {
            final Charset charset = StandardCharsets.US_ASCII;
            final int maxSize = 0;

            assertThatThrownBy(
                () -> StringCodec.getCodec(charset, maxSize))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(StringCodec.INVALID_MAX_SIZE);
        } // end of testInvalidStringCodecZeroMaxSize()

        @Test
        public void testInvalidStringCodecNullAnnotation()
        {
            final EfsStringInfo info = null;

            assertThatThrownBy(
                () -> StringCodec.getCodec(info))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(StringCodec.NULL_INFO);
        } // end of testInvalidStringCodecNullAnnotation()

        @Test
        public void testInvalidStringCodecUnknownCharsetName()
        {
            final String charsetName = "foobar";
            final int maxSize = 64;
            final EfsStringInfo info =
                generateStringInfo(charsetName, maxSize);

            assertThatThrownBy(
                () -> StringCodec.getCodec(info))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(StringCodec.INVALID_CHARSET,
                            charsetName);
        } // end of testInvalidStringCodecUnknownCharsetName()

        @Test
        public void testInvalidStringCodecInfoZeroMaxSize()
        {
            final String charsetName = "UTF-16";
            final int maxSize = 0;
            final EfsStringInfo info =
                generateStringInfo(charsetName, maxSize);

            assertThatThrownBy(
                () -> StringCodec.getCodec(info))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(StringCodec.INVALID_MAX_SIZE);
        } // end of testInvalidStringCodecInfoZeroMaxSize()

        @Test
        public void testInvalidArrayCodecNullSubtype()
        {
            final Class<String> subtype = null;
            final StringCodec subtypeCodec = sStringCodec;

            assertThatThrownBy(
                () -> ArrayCodec.getCodec(subtype,
                                          subtypeCodec))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(ArrayCodec.NULL_SUBTYPE);
        } // end of testInvalidArrayCodecNullSubtype()

        @Test
        public void testInvalidArrayCodecNullSubtypeCodec()
        {
            final Class<String> subtype = String.class;
            final StringCodec subtypeCodec = null;

            assertThatThrownBy(
                () -> ArrayCodec.getCodec(subtype,
                                          subtypeCodec))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(ArrayCodec.NULL_SUBTYPE_CODEC);
        } // end of testInvalidArrayCodecNullSubtypeCodec()

        @Test
        public void testInvalidArrayCodecMaxSize()
        {
            final Class<String> subtype = String.class;
            final StringCodec subtypeCodec = sStringCodec;
            final int maxSize = 0;

            assertThatThrownBy(
                () -> ArrayCodec.getCodec(subtype,
                                          subtypeCodec,
                                          maxSize))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ArrayCodec.INVALID_MAX_ARRAY_SIZE);
        } // end of testInvalidArrayCodecMaxSize()

        @Test
        public void testInvalidListCodecNullSubtypeCodec()
        {
            final StringCodec subtypeCodec = null;

            assertThatThrownBy(
                () -> ListCodec.getCodec(subtypeCodec))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(ListCodec.NULL_SUBTYPE_CODEC);
        } // end of testInvalidListCodecNullSubtypeCodec()

        @Test
        public void testInvalidListCodecMaxSize()
        {
            final StringCodec subtypeCodec = sStringCodec;
            final int maxSize = 0;

            assertThatThrownBy(
                () -> ListCodec.getCodec(subtypeCodec, maxSize))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ListCodec.INVALID_MAX_LIST_SIZE);
        } // end of testInvalidListCodecMaxSize()

        @Test
        public void testInvalidEnumCodecNullEnumClass()
        {
            final Class<TestState> enumClass = null;

            assertThatThrownBy(
                () -> EnumCodec.getCodec(enumClass))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EnumCodec.NULL_ENUM_CLASS);
        } // end of testInvalidEnumCodecNullEnumClass()
    } // end of class EfsEventHeaderValidationFailures

    @Nested
    public final class DecodeFailures
    {
        @Test
        public void testClassCodecNameMissing()
        {
            final String valueIn = "";
            final UnsafeBuffer buffer =
                new UnsafeBuffer(new byte[BUFFER_SIZE]);
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.wrap(0, buffer);
            final ClassCodec codec = ClassCodec.getCodec();
            final EfsInputBuffer inputBuffer;

            outputBuffer.putInt(0);
            sStringCodec.encode(valueIn, outputBuffer);

            inputBuffer =
                EfsInputBuffer.wrap(
                    0, outputBuffer.offset(), buffer);

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(ClassCodec.MISSING_CLASS_NAME);
        } // end of testClassCodecNameMissing()

        @Test
        public void testClassCodecUnknownClassName()
        {
            final String valueIn = "foo.bar.Baz";
            final UnsafeBuffer buffer =
                new UnsafeBuffer(new byte[BUFFER_SIZE]);
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.wrap(0, buffer);
            final ClassCodec codec = ClassCodec.getCodec();
            final EfsInputBuffer inputBuffer;

            outputBuffer.putInt(0);
            sStringCodec.encode(valueIn, outputBuffer);

            inputBuffer =
                EfsInputBuffer.wrap(
                    0, outputBuffer.offset(), buffer);

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(ClassCodec.UNKNOWN_CLASS, valueIn);
        } // end of testClassCodecUnknownClassName()

        @Test
        public void testClassCodecEmptyClassName()
        {
            final String valueIn = "";
            final int length = (2 * Integer.BYTES);
            final ClassCodec codec = ClassCodec.getCodec();
            final EfsInputBuffer inputBuffer =
                EfsInputBuffer.wrap(
                    0, length, encodeString(valueIn));

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(ClassCodec.MISSING_CLASS_NAME);
        } // end of testClassCodecEmptyClassName()

        @Test
        public void testEnumCodecNullEnumClass()
        {
            final Class<TestState> enumClass = null;

            assertThatThrownBy(() -> EnumCodec.getCodec(enumClass))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EnumCodec.NULL_ENUM_CLASS);
        } // end of testEnumCodecNullEnumClass()

        @Test
        public void testEnumCodecNegativeValue()
        {
            final int valueIn = -1;
            final int length = 1;
            final EnumCodec codec =
                EnumCodec.getCodec(TestState.class);
            final EfsInputBuffer inputBuffer =
                EfsInputBuffer.wrap(
                    0, length, encodeInteger(valueIn));
            final String text =
                String.format(DecodeException.EXTRACT_OOB,
                              4,
                              0);

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(text);
        } // end of testEnumCodecNegativeValue()

        @Test
        public void testEnumCodecInvalidValue()
        {
            final int valueIn =
                ((TestState.values()).length + 1);
            final int length = 1;
            final EnumCodec codec =
                EnumCodec.getCodec(TestState.class);
            final EfsInputBuffer inputBuffer =
                EfsInputBuffer.wrap(
                    0, length, encodeInteger(valueIn));
            final String text =
                String.format(DecodeException.EXTRACT_OOB,
                              4,
                              0);

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(text);
        } // end of testEnumCodecInvalidValue()

        @Test
        public void testStringCodecBufferUnderflow()
        {
            assertDecodeUnderflow(sStringCodec);
        } // end of testStringCodecBufferUnderflow()

        @Test
        public void testStringCodecBufferUnderflow2()
        {
            final short size = 40;
            final StringCodec codec = sStringCodec;
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;
            final String text =
                String.format(DecodeException.EXTRACT_OOB,
                              44,
                              3);

            aeronBuffer.putInt(0, size);

            inputBuffer = EfsInputBuffer.wrap(0, 4, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(text);
        } // end of testStringCodecBufferUnderflow2()

        @Test
        public void testStringCodecNegativeSize()
        {
            final int size = -1;
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[BUFFER_SIZE]);
            final StringCodec codec = sStringCodec;
            final EfsInputBuffer inputBuffer;

            aeronBuffer.putInt(0, size);

            inputBuffer =
                EfsInputBuffer.wrap(0, BUFFER_SIZE, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(StringCodec.NEGATIVE_SIZE);
        } // end of testStringCodecNegativeSize()

        @Test
        public void testStringCodecExceedsMaxSize()
        {
            final int bufferSize = 32;
            final int size = (bufferSize + 1);
            final StringCodec codec =
                StringCodec.getCodec(
                    StandardCharsets.US_ASCII, bufferSize);
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[bufferSize]);
            final EfsInputBuffer inputBuffer;
            final String text =
                String.format(StringCodec.STRING_TOO_BIG,
                              size,
                              bufferSize);

            aeronBuffer.putInt(0, size);

            inputBuffer =
                EfsInputBuffer.wrap(0, bufferSize, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(text);
        } // end of testStringCodecExceedsMaxSize()

        @Test
        public void testDecodeExceptionThrown()
        {
            final IDecoder<String> decoder =
                buffer -> {
                    throw (new DecodeException("decode failure"));
                };
            final EfsInputBuffer inputBuffer =
                EfsInputBuffer.wrap(
                    0, 0, new UnsafeBuffer(new byte[0]));

            assertThatThrownBy(() -> decoder.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage("decode failure");
        } // end of testDecodeExceptionThrown()

        @Test
        public void testArrayCodecBufferUnderflow()
        {
            assertDecodeUnderflow(
                ArrayCodec.getCodec(
                    String.class, sStringCodec));
        } // end of testArrayCodecBufferUnderflow()

        @Test
        public void testArrayCodecNegativeSize()
        {
            final int size = -1;
            final ArrayCodec<String, StringCodec> codec =
                ArrayCodec.getCodec(
                    String.class, sStringCodec);
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;

            aeronBuffer.putInt(0, size);

            inputBuffer = EfsInputBuffer.wrap(0, 8, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(ArrayCodec.NEGATIVE_SIZE);
        } // end of testArrayCodecNegativeSize()

        @Test
        public void testArrayCodecExceedsMaxSize()
        {
            final int maxSize = 64;
            final int size = (maxSize + 1);
            final ArrayCodec<String, StringCodec> codec =
                ArrayCodec.getCodec(
                    String.class, sStringCodec, maxSize);
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;
            final String text =
                String.format(
                    "encoded array size %,d > %,d",
                    size,
                    maxSize);

            aeronBuffer.putInt(0, size);

            inputBuffer = EfsInputBuffer.wrap(0, 8, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(text);
        } // end of testArrayCodecExceedsMaxSize()

        @Test
        public void testListCodecBufferUnderflow()
        {
            assertDecodeUnderflow(ListCodec.getCodec(sStringCodec));
        } // end of testListCodecBufferUnderflow()

        @Test
        public void testListCodecNegativeSize()
        {
            final int size = -1;
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;

            aeronBuffer.putInt(0, size);
            inputBuffer = EfsInputBuffer.wrap(0, 4, aeronBuffer);

            assertThatThrownBy(
                () -> ListCodec.getCodec(sStringCodec)
                               .decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(ListCodec.NEGATIVE_SIZE);
        } // end of testListCodecNegativeSize()

        @Test
        public void testListCodecExceedsMaxSizeOnDecode()
        {
            final int maxSize = 1;
            final int size = maxSize + 1;
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;
            final ListCodec<String, StringCodec> codec =
                ListCodec.getCodec(sStringCodec, maxSize);
            final String text =
                String.format(
                    "encoded list size %,d > %,d",
                    size,
                    maxSize);

            aeronBuffer.putInt(0, size);
            inputBuffer = EfsInputBuffer.wrap(0, 4, aeronBuffer);

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(text);
        } // end of testListCodecExceedsMaxSizeOnDecode()

        @Test
        public void testBigDecimalCodecBufferUnderflow()
        {
            assertDecodeUnderflow(BigDecimalCodec.getCodec());
        } // end of testBigDecimalCodecBufferUnderflow()

        @Test
        public void testBigIntegerCodecBufferUnderflow()
        {
            assertDecodeUnderflow(BigIntegerCodec.getCodec());
        } // end of testBigIntegerCodecBufferUnderflow()

        @Test
        public void testBigIntegerNegativeSize()
        {
            final int size = -1;
            final BigIntegerCodec codec =
                BigIntegerCodec.getCodec();
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;

            aeronBuffer.putInt(0, size);

            inputBuffer = EfsInputBuffer.wrap(0, 4, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(StringCodec.NEGATIVE_SIZE);
        } // end of testBigIntegerNegativeSize()

        @Test
        public void testBigIntegerExceedsMaxSize()
        {
            final int size =
                (BigIntegerCodec.MAX_VALUE_SIZE + 1);
            final BigIntegerCodec codec =
                BigIntegerCodec.getCodec();
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;
            final String text =
                String.format(
                    BigIntegerCodec.SIZE_TOO_BIG,
                    size,
                    BigIntegerCodec.MAX_VALUE_SIZE);

            aeronBuffer.putInt(0, size);

            inputBuffer = EfsInputBuffer.wrap(0, 8, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(text);
        } // end of testBigIntegerExceedsMaxSize()

        @Test
        public void testBigIntegerBufferUnderflow2()
        {
            final int size = 20;
            final BigIntegerCodec codec =
                BigIntegerCodec.getCodec();
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[4]);
            final EfsInputBuffer inputBuffer;

            aeronBuffer.putInt(0, size);

            inputBuffer = EfsInputBuffer.wrap(0, 8, aeronBuffer);

            assertThatThrownBy(
                () -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage("BigInteger decode failed");
        } // end of testBigIntegerBufferUnderflow2()

        @Test
        public void testClassCodecBufferUnderflow()
        {
            assertDecodeUnderflow(ClassCodec.<String>getCodec());
        } // end of testClassCodecBufferUnderflow()

        @Test
        @SuppressWarnings ("unchecked")
        public void testDecimal4jCodecBufferUnderflow()
        {
            final Decimal4jCodec<Decimal2f> codec =
                (Decimal4jCodec<Decimal2f>)
                    Decimal4jCodec.getCodec();

            assertDecodeUnderflow(codec);
        } // end of testDecimal4jCodecBufferUnderflow()

        @Test
        public void testDurationCodecBufferUnderflow()
        {
            assertDecodeUnderflow(DurationCodec.getCodec());
        } // end of testDurationCodecBufferUnderflow()

        @Test
        public void testEfsEventHeaderCodecBufferUnderflow()
        {
            assertDecodeUnderflow(EfsEventHeaderCodec.getCodec());
        } // end of testEfsEventHeaderCodecBufferUnderflow()

        @Test
        public void testEnumCodecBufferUnderflow()
        {
            assertDecodeUnderflow(
                EnumCodec.getCodec(TestState.class));
        } // end of testEnumCodecBufferUnderflow()

        @Test
        public void testEnumCodecInvalidOrdinal0()
        {
            final int valueIn = -1;
            final int length = Integer.BYTES;
            final EnumCodec<TestState> codec =
                EnumCodec.getCodec(TestState.class);
            final EfsInputBuffer inputBuffer =
                EfsInputBuffer.wrap(
                    0, length, encodeInteger(valueIn));

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(EnumCodec.INVALID_ORDINAL,
                            TestState.class.getName(),
                            valueIn);
        } // end of testEnumCodecInvalidOrdinal0()

        @Test
        public void testEnumCodecInvalidOrdinal1()
        {
            final int valueIn = (TestState.values()).length;
            final int length = Integer.BYTES;
            final EnumCodec<TestState> codec =
                EnumCodec.getCodec(TestState.class);
            final EfsInputBuffer inputBuffer =
                EfsInputBuffer.wrap(
                    0, length, encodeInteger(valueIn));

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(EnumCodec.INVALID_ORDINAL,
                            TestState.class.getName(),
                            valueIn);
        } // end of testEnumCodecInvalidOrdinal1()

        @Test
        public void testFileCodecBufferUnderflow()
        {
            assertDecodeUnderflow(FileCodec.getCodec());
        } // end of testFileCodecBufferUnderflow()

        @Test
        public void testInstantCodecBufferUnderflow()
        {
            assertDecodeUnderflow(InstantCodec.getCodec());
        } // end of testInstantCodecBufferUnderflow()

        @Test
        public void testLocalDateCodecBufferUnderflow()
        {
            assertDecodeUnderflow(LocalDateCodec.getCodec());
        } // end of testLocalDateCodecBufferUnderflow()

        @Test
        public void testLocalDateTimeCodecBufferUnderflow()
        {
            assertDecodeUnderflow(LocalDateTimeCodec.getCodec());
        } // end of testLocalDateTimeCodecBufferUnderflow()

        @Test
        public void testLocalTimeCodecBufferUnderflow()
        {
            assertDecodeUnderflow(LocalTimeCodec.getCodec());
        } // end of testLocalTimeCodecBufferUnderflow()

        @Test
        public void testMonthDayCodecBufferUnderflow()
        {
            assertDecodeUnderflow(MonthDayCodec.getCodec());
        } // end of testMonthDayCodecBufferUnderflow()

        @Test
        public void testOffsetDateTimeCodecBufferUnderflow()
        {
            assertDecodeUnderflow(OffsetDateTimeCodec.getCodec());
        } // end of testOffsetDateTimeCodecBufferUnderflow()

        @Test
        public void testOffsetTimeCodecBufferUnderflow()
        {
            assertDecodeUnderflow(OffsetTimeCodec.getCodec());
        } // end of testOffsetTimeCodecBufferUnderflow()

        @Test
        public void testPeriodCodecBufferUnderflow()
        {
            assertDecodeUnderflow(PeriodCodec.getCodec());
        } // end of testPeriodCodecBufferUnderflow()

        @Test
        public void testURICodecBufferUnderflow()
        {
            assertDecodeUnderflow(URICodec.getCodec());
        } // end of testURICodecBufferUnderflow()

        @Test
        public void testURICodecInvalidURI()
        {
            final String valueIn = "[foo.bar/baz]";
            final int length =
                (valueIn.length() + Integer.BYTES);
            final URICodec codec = URICodec.getCodec();
            final EfsInputBuffer inputBuffer =
                EfsInputBuffer.wrap(
                    0, length, encodeString(valueIn));

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage(URICodec.INVALID_URI, valueIn);
        } // end of testURICodecInvalidURI()

        @Test
        public void testUUIDCodecBufferUnderflow()
        {
            assertDecodeUnderflow(UUIDCodec.getCodec());
        } // end of testUUIDCodecBufferUnderflow()

        @Test
        public void testYearCodecBufferUnderflow()
        {
            assertDecodeUnderflow(YearCodec.getCodec());
        } // end of testYearCodecBufferUnderflow()

        @Test
        public void testYearMonthCodecBufferUnderflow()
        {
            assertDecodeUnderflow(YearMonthCodec.getCodec());
        } // end of testYearMonthCodecBufferUnderflow()

        @Test
        public void testZoneIdCodecBufferUnderflow()
        {
            assertDecodeUnderflow(ZoneIdCodec.getCodec());
        } // end of testZoneIdCodecBufferUnderflow()

        @Test
        public void testZoneIdCodecInvalidId()
        {
            final String zoneId = "foobar";
            final UnsafeBuffer buffer =
                new UnsafeBuffer(new byte[BUFFER_SIZE]);
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.wrap(0, buffer);
            final ZoneIdCodec codec = ZoneIdCodec.getCodec();
            final EfsInputBuffer inputBuffer;

            sStringCodec.encode(zoneId, outputBuffer);
            inputBuffer =
                EfsInputBuffer.wrap(0, BUFFER_SIZE, buffer);

            assertThatThrownBy(() -> codec.decode(inputBuffer))
                .isInstanceOf(DecodeException.class)
                .hasMessage("ZoneId decode failure");
        } // end of testZoneIdCodecInvalidId()

        @Test
        public void testZoneOffsetCodecBufferUnderflow()
        {
            assertDecodeUnderflow(ZoneOffsetCodec.getCodec());
        } // end of testZoneOffsetCodecBufferUnderflow()

        @Test
        public void testZonedDateTimeCodecBufferUnderflow()
        {
            assertDecodeUnderflow(ZonedDateTimeCodec.getCodec());
        } // end of testZonedDateTimeCodecBufferUnderflow()

        private <T> void assertDecodeUnderflow(final IDecoder<T> decoder)
        {
            assertThatThrownBy(() -> decodeUnderflow(decoder))
                .isInstanceOf(DecodeException.class);
        } // end of assertDecodeUnderflow(IDecoder)

        private <T> void decodeUnderflow(final IDecoder<T> decoder)
        {
            final UnsafeBuffer aeronBuffer =
                new UnsafeBuffer(new byte[SMALL_BUFFER_SIZE]);
            final EfsInputBuffer inputBuffer;

            aeronBuffer.putByte(0, (byte) 1);
            inputBuffer =
                EfsInputBuffer.wrap(
                    0, SMALL_BUFFER_SIZE, aeronBuffer);

            decoder.decode(inputBuffer);
        } // end of decodeUnderflow(IDecoder)
    } // end of class DecodeFailures

    @Nested
    public final class EncodeFailures
    {
        @Test
        public void testStringCodecBufferOverflow()
        {
            final String value = "value";
            final StringCodec codec = sStringCodec;
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.wrap(
                    0, new UnsafeBuffer(new byte[4]));

            assertThatThrownBy(
                () -> codec.encode(value, outputBuffer))
                .isInstanceOf(EncodeException.class)
                .hasMessage(StringCodec.ENCODE_FAILED);
        } // end of testStringCodecBufferOverflow()

        @Test
        public void testEncodeExceptionThrown()
        {
            final IEncoder<String> encoder = new TestEncoder();
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.wrap(
                    0, new UnsafeBuffer(new byte[BUFFER_SIZE]));

            assertThatThrownBy(
                () -> encoder.encode("value", outputBuffer))
                .isInstanceOf(EncodeException.class)
                .hasMessage("encode failure");
        } // end of testEncodeExceptionThrown()

        @Test
        public void testArrayCodecBufferOverflow()
        {
            assertEncodeOverflow(
                ArrayCodec.getCodec(
                    String.class, sStringCodec),
                new String[] {"overflow"});
        } // end of testArrayCodecBufferOverflow()

        @Test
        public void testArrayCodecExceedsMaxSize()
        {
            final int maxSize = 64;
            final int size = (maxSize + 1);
            final String[] value = new String[size];
            final ArrayCodec<String, StringCodec> codec =
                ArrayCodec.getCodec(
                    String.class, sStringCodec, maxSize);
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.
                wrap(0,
                     new UnsafeBuffer(new byte[BUFFER_SIZE]));

            assertThatThrownBy(
                () -> codec.encode(value, outputBuffer))
                .isInstanceOf(EncodeException.class)
                .hasMessage(ArrayCodec.ARRAY_TOO_BIG,
                            maxSize);
        } // end of testArrayCodecExceedsMaxSize()

        @Test
        public void testListCodecBufferOverflow()
        {
            assertEncodeOverflow(
                ListCodec.getCodec(sStringCodec),
                List.of("overflow"));
        } // end of testListCodecBufferOverflow()

        @Test
        public void testListCodecExceedsMaxSizeOnEncode()
        {
            final int maxSize = 1;
            final List<String> value =
                List.of("alpha", "beta");
            final ListCodec<String, StringCodec> codec =
                ListCodec.getCodec(sStringCodec, maxSize);
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.wrap(
                    0, new UnsafeBuffer(new byte[BUFFER_SIZE]));

            assertThatThrownBy(() -> codec.encode(value, outputBuffer))
                .isInstanceOf(EncodeException.class)
                .hasMessage(
                    String.format(ListCodec.LIST_TOO_BIG, maxSize));
        } // end of testListCodecExceedsMaxSizeOnEncode()

        @Test
        public void testBigDecimalCodecBufferOverflow()
        {
            assertEncodeOverflow(
                BigDecimalCodec.getCodec(),
                new BigDecimal("12345.6789"));
        } // end of testBigDecimalCodecBufferOverflow()

        @Test
        public void testBigDecimalCodecBufferOverflow2()
        {
            final BigDecimal value =
                new BigDecimal("12345.6789");
            final BigDecimalCodec codec =
                BigDecimalCodec.getCodec();
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.
                wrap(0, new UnsafeBuffer(new byte[8]));

            assertThatThrownBy(
                () -> codec.encode(value, outputBuffer))
                .isInstanceOf(EncodeException.class)
                .hasMessage("BigDecimal encoding failed");
        } // end of testBigDecimalCodecBufferOverflow2()

        @Test
        public void testBigIntegerCodecBufferOverflow()
        {
            assertEncodeOverflow(
                BigIntegerCodec.getCodec(),
                new BigInteger("12345678901234567890"));
        } // end of testBigIntegerCodecBufferOverflow()

        @Test
        public void testBigIntegerExceedsMaxSize()
        {
            final int size =
                (BigIntegerCodec.MAX_VALUE_SIZE + 1);
            final BigInteger value =
                generateReallyBigInteger(size);
            final BigIntegerCodec codec =
                BigIntegerCodec.getCodec();
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.
                wrap(0,
                     new UnsafeBuffer(new byte[BUFFER_SIZE]));
            final String text =
                String.format(BigIntegerCodec.SIZE_TOO_BIG,
                              size,
                              BigIntegerCodec.MAX_VALUE_SIZE);

            assertThatThrownBy(
                () -> codec.encode(value, outputBuffer))
                .isInstanceOf(EncodeException.class)
                .hasMessage(text);
        } // end of testBigIntegerExceedsMaxSize()

        @Test
        public void testClassCodecBufferOverflow()
        {
            assertEncodeOverflow(
                ClassCodec.getCodec(), String.class);
        } // end of testClassCodecBufferOverflow()

        @Test
        @SuppressWarnings ("unchecked")
        public void testDecimal4jCodecBufferOverflow()
        {
            final Decimal4jCodec<Decimal2f> codec =
                (Decimal4jCodec<Decimal2f>)
                    Decimal4jCodec.getCodec();
            final Decimal2f value =
                Decimal2f.valueOfUnscaled(1234L, 2);

            assertEncodeOverflow(codec, value);
        } // end of testDecimal4jCodecBufferOverflow()

        @Test
        public void testDurationCodecBufferOverflow()
        {
            assertEncodeOverflow(
                DurationCodec.getCodec(),
                Duration.ofSeconds(123, 456_789_000));
        } // end of testDurationCodecBufferOverflow()

        @Test
        public void testEfsEventHeaderCodecBufferOverflow()
        {
            assertEncodeOverflow(
                EfsEventHeaderCodec.getCodec(),
                new EfsEventHeader(123L, 42L));
        } // end of testEfsEventHeaderCodecBufferOverflow()

        @Test
        public void testEnumCodecBufferOverflow()
        {
            assertEncodeOverflow(
                EnumCodec.getCodec(TestState.class), TestState.RUNNING);
        } // end of testEnumCodecBufferOverflow()

        @Test
        public void testFileCodecBufferOverflow()
        {
            assertEncodeOverflow(
                FileCodec.getCodec(),
                new File("test/data/example.txt"));
        } // end of testFileCodecBufferOverflow()

        @Test
        public void testInstantCodecBufferOverflow()
        {
            assertEncodeOverflow(
                InstantCodec.getCodec(),
                Instant.parse("2024-06-07T08:09:10.123456789Z"));
        } // end of testInstantCodecBufferOverflow()

        @Test
        public void testLocalDateCodecBufferOverflow()
        {
            assertEncodeOverflow(
                LocalDateCodec.getCodec(), LocalDate.of(2024, 6, 7));
        } // end of testLocalDateCodecBufferOverflow()

        @Test
        public void testLocalDateTimeCodecBufferOverflow()
        {
            assertEncodeOverflow(
                LocalDateTimeCodec.getCodec(),
                LocalDateTime.of(
                    2024, 6, 7, 8, 9, 10, 123_456_789));
        } // end of testLocalDateTimeCodecBufferOverflow()

        @Test
        public void testLocalTimeCodecBufferOverflow()
        {
            assertEncodeOverflow(
                LocalTimeCodec.getCodec(),
                LocalTime.of(8, 9, 10, 123_456_789));
        } // end of testLocalTimeCodecBufferOverflow()

        @Test
        public void testMonthDayCodecBufferOverflow()
        {
            assertEncodeOverflow(
                MonthDayCodec.getCodec(), MonthDay.of(6, 7));
        } // end of testMonthDayCodecBufferOverflow()

        @Test
        public void testOffsetDateTimeCodecBufferOverflow()
        {
            final ZoneOffset zoneOffset =
                ZoneOffset.ofHoursMinutes(5, 30);
            final OffsetDateTime value =
                OffsetDateTime.of(
                    2024, 6, 7, 8, 9, 10, 123_456_789, zoneOffset);

            assertEncodeOverflow(OffsetDateTimeCodec.getCodec(), value);
        } // end of testOffsetDateTimeCodecBufferOverflow()

        @Test
        public void testOffsetTimeCodecBufferOverflow()
        {
            final ZoneOffset zoneOffset =
                ZoneOffset.ofHoursMinutes(-4, 0);
            final OffsetTime value =
                OffsetTime.of(8, 9, 10, 123_456_789, zoneOffset);

            assertEncodeOverflow(OffsetTimeCodec.getCodec(), value);
        } // end of testOffsetTimeCodecBufferOverflow()

        @Test
        public void testPeriodCodecBufferOverflow()
        {
            assertEncodeOverflow(
                PeriodCodec.getCodec(), Period.of(2, 3, 5));
        } // end of testPeriodCodecBufferOverflow()

        @Test
        public void testStringCodecBufferOverflowUsingHelper()
        {
            assertEncodeOverflow(
                sStringCodec, "codec round-trip");
        } // end of testStringCodecBufferOverflowUsingHelper()

        @Test
        public void testStringCodecExceedsMaxSize()
        {
            final int size =
                (StringCodec.DEFAULT_MAX_ALLOWED_SIZE + 1);
            final String value = generateReallyBigString(size);
            final StringCodec codec = sStringCodec;
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.
                wrap(0,
                     new UnsafeBuffer(new byte[BUFFER_SIZE]));
            final String text =
                String.format(StringCodec.STRING_TOO_BIG,
                              size,
                              BUFFER_SIZE);

            assertThatThrownBy(
                () -> codec.encode(value, outputBuffer))
                .isInstanceOf(EncodeException.class)
                .hasMessage(text);
        } // end of testStringCodecExceedsMaxSize()

        @Test
        public void testURICodecBufferOverflow()
        {
            assertEncodeOverflow(
                URICodec.getCodec(),
                URI.create("https://example.com/path?q=value"));
        } // end of testURICodecBufferOverflow()

        @Test
        public void testUUIDCodecBufferOverflow()
        {
            assertEncodeOverflow(
                UUIDCodec.getCodec(),
                UUID.fromString(
                    "123e4567-e89b-12d3-a456-426614174000"));
        } // end of testUUIDCodecBufferOverflow()

        @Test
        public void testYearCodecBufferOverflow()
        {
            assertEncodeOverflow(YearCodec.getCodec(), Year.of(2024));
        } // end of testYearCodecBufferOverflow()

        @Test
        public void testYearMonthCodecBufferOverflow()
        {
            assertEncodeOverflow(
                YearMonthCodec.getCodec(), YearMonth.of(2024, 6));
        } // end of testYearMonthCodecBufferOverflow()

        @Test
        public void testZoneIdCodecBufferOverflow()
        {
            assertEncodeOverflow(
                ZoneIdCodec.getCodec(), ZoneId.of("Europe/Paris"));
        } // end of testZoneIdCodecBufferOverflow()

        @Test
        public void testZoneOffsetCodecBufferOverflow()
        {
            assertEncodeOverflow(
                ZoneOffsetCodec.getCodec(),
                ZoneOffset.ofHoursMinutes(5, 30));
        } // end of testZoneOffsetCodecBufferOverflow()

        @Test
        public void testZonedDateTimeCodecBufferOverflow()
        {
            final ZonedDateTime value =
                ZonedDateTime.of(
                    2024,
                    6,
                    7,
                    8,
                    9,
                    10,
                    123_456_789,
                    ZoneId.of("Europe/Paris"));

            assertEncodeOverflow(ZonedDateTimeCodec.getCodec(), value);
        } // end of testZonedDateTimeCodecBufferOverflow()

        private <T> void assertEncodeOverflow(final IEncoder<T> encoder,
                                              final T value)
        {
            assertThatThrownBy(() -> encodeOverflow(encoder, value))
                .isInstanceOf(EncodeException.class);
        } // end of assertEncodeOverflow(IEncoder, T)

        private <T> void encodeOverflow(final IEncoder<T> encoder,
                                        final T value)
        {
            final MutableDirectBuffer aeronBuffer =
                new UnsafeBuffer(new byte[SMALL_BUFFER_SIZE]);
            final EfsOutputBuffer outputBuffer =
                EfsOutputBuffer.wrap(0, aeronBuffer);

            encoder.encode(value, outputBuffer);
        } // end of encodeOverflow(IEncoder, T)
    } // end of class EncodeFailures

    //
    // JUnit Tests.
    //-----------------------------------------------------------

    /**
     * Encodes given value to aeron buffer using codec and then
     * returns value decoded from same aeron buffer.
     * @param <T> encoded, decoded value type.
     * @param codec use this codec to encode and decode value.
     * @param value encode this value.
     * @return decoded value.
     */
    private <T> T encodeAndDecode(final ICodec<T> codec,
                                  final T value)
    {
        final UnsafeBuffer buffer =
            new UnsafeBuffer(new byte[BUFFER_SIZE]);
        final EfsOutputBuffer outputBuffer =
            EfsOutputBuffer.wrap(0, buffer);
        final EfsInputBuffer inputBuffer;

        codec.encode(value, outputBuffer);
        inputBuffer =
            EfsInputBuffer.wrap(0, BUFFER_SIZE, buffer);

        assertThat(inputBuffer.bufferCapacity())
            .isGreaterThan(0);

        return (codec.decode(inputBuffer));
    } // end of encodeAndDecode(ICodec, T)

    /**
     * Encodes given string value to an aeron buffer returning
     * aeron buffer.
     * @param value encode this string value.
     * @return aeron buffer.
     */
    private UnsafeBuffer encodeString(final String value)
    {
        final UnsafeBuffer buffer =
            new UnsafeBuffer(new byte[BUFFER_SIZE]);
        final StringCodec codec = sStringCodec;
        final EfsOutputBuffer outputBuffer =
            EfsOutputBuffer.wrap(0, buffer);

        codec.encode(value, outputBuffer);

        return (buffer);
    } // end of encodeString(String)

    /**
     * Encodes given integer value to an aeron buffer returning
     * aeron buffer.
     * @param value encode this integer value.
     * @return aeron buffer.
     */
    private UnsafeBuffer encodeInteger(final int value)
    {
        final UnsafeBuffer buffer =
            new UnsafeBuffer(new byte[BUFFER_SIZE]);
        final EfsOutputBuffer outputBuffer =
            EfsOutputBuffer.wrap(0, buffer);

        outputBuffer.putInt(value);

        return (buffer);
    } // end of encodeInteger(int)

    private BigInteger generateReallyBigInteger(final int size)
    {
        final byte[] value = new byte[size];
        int index;
        int nextValue;

        for (index = 0, nextValue = 1;
             index < size;
             ++index, nextValue = ((nextValue + 1) % 16))
        {
            value[index] = (byte) nextValue;
        }

        return (new BigInteger(value));
    } // end of generateReallyBigInteger(int)

    private String generateReallyBigString(final int size)
    {
        final String chars =
            "abcdefghijklmnopqrstuvwxyz0123456789";
        final int numChars = chars.length();
        final StringBuilder builder = new StringBuilder(size);
        int index;
        int nextValue;

        for (index = 0, nextValue = 0;
             index < size;
             ++index, nextValue = ((nextValue + 1) % numChars))
        {
            builder.append(chars.charAt(nextValue));
        }

        return (builder.toString());
    } // end of generateReallyBigString(int)

    private EfsStringInfo generateStringInfo(final String charsetName,
                                             final int maxSize)
    {
        final EfsStringInfo retval =
            new EfsStringInfo()
            {
                @Override
                public String charset()
                {
                    return (charsetName);
                } // end of charset()

                @Override
                public int maximumSize()
                {
                    return (maxSize);
                } // end of maximumSize()

                @Override
                public Class<? extends Annotation> annotationType()
                {
                    return (EfsStringInfo.class);
                } // end of annotationType()
            };

        return (retval);
    } // end of generateStringInfo(String, int)

//---------------------------------------------------------------
// Inner classes.
//

    private static final class TestEncoder
        implements IEncoder<String>
    {
    //-----------------------------------------------------------
    // Member data.
    //

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        private TestEncoder()
        {}

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // IEncoder Interface Implementation.
        //

        @Override
        public Class<?> encodedClass()
        {
            return (String.class);
        } // end of encodedClass()

        @Override
        public EfsOutputBuffer encode(String value,
                                      EfsOutputBuffer buffer)
        {
            throw (new EncodeException("encode failure"));
        } // end of encode(String, EfsOutputBuffer)

        //
        // end of IEncoder Interface Implementation.
        //-------------------------------------------------------
    } // end of class TestEncoder
} // end of class CodecTest