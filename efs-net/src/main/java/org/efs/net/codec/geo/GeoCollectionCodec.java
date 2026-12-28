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

package org.efs.net.codec.geo;

import com.google.common.collect.ImmutableMap;
import jakarta.annotation.Nullable;
import java.util.Map;
import javax.annotation.concurrent.ThreadSafe;
import net.sf.eBusx.geo.GeoCircle;
import net.sf.eBusx.geo.GeoCollection;
import net.sf.eBusx.geo.GeoEllipse;
import net.sf.eBusx.geo.GeoLineString;
import net.sf.eBusx.geo.GeoMultiLineString;
import net.sf.eBusx.geo.GeoMultiPoint;
import net.sf.eBusx.geo.GeoMultiPolygon;
import net.sf.eBusx.geo.GeoObject;
import net.sf.eBusx.geo.GeoPoint;
import net.sf.eBusx.geo.GeoPolygon;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.EnumCodec;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes a {@link GeoCollection} instance. This codec
 * explicitly disallows nested {@code GeoCollection}s. That is,
 * given {@code GeoCollection} instance may <em>not</em> contain
 * another {@code GeoCollection} instance. Does not allow
 * collection to contain {@code null} values.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoCollectionCodec
    extends GeoObjectCodec
    implements ICodec<GeoCollection>
{
//---------------------------------------------------------------
// Member enum.
//

    /**
     * Enumerates {@code GeoObject} subtypes supported by this
     * codec. Maps subtype to its supporting codec.
     */
    private enum GeoObjectType
    {
        GEO_POINT (GeoPointCodec.getCodec()),
        GEO_CIRCLE (GeoCircleCodec.getCodec()),
        GEO_ELLIPSE (GeoEllipseCodec.getCodec()),
        GEO_POLYGON (GeoPolygonCodec.getCodec()),
        GEO_LINESTRING (GeoLineStringCodec.getCodec()),
        GEO_MULTI_POINT (GeoMultiPointCodec.getCodec()),
        GEO_MULTI_LINESTRING (GeoMultiLineStringCodec.getCodec()),
        GEO_MULTI_POLYGON (GeoMultiPolygonCodec.getCodec());

    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Statics.
        //

        /**
         * Maps {@code GeoObject}-subtype class name to its
         * enum value. Used when encoding {@code GeoCollection}.
         */
        private static final Map<String, GeoObjectType> sSubTypes;

        // Class static initialization.
        static
        {
            final ImmutableMap.Builder<String, GeoObjectType> builder =
                ImmutableMap.builder();
            Class<? extends GeoObject> gc;
            GeoObjectType got;

            gc = GeoPoint.class;
            got = GEO_POINT;
            builder.put(gc.getName(), got);

            gc = GeoCircle.class;
            got = GEO_CIRCLE;
            builder.put(gc.getName(), got);

            gc = GeoEllipse.class;
            got = GEO_ELLIPSE;
            builder.put(gc.getName(), got);

            gc = GeoPolygon.class;
            got = GEO_POLYGON;
            builder.put(gc.getName(), got);

            gc = GeoLineString.class;
            got = GEO_LINESTRING;
            builder.put(gc.getName(), got);

            gc = GeoMultiPoint.class;
            got = GEO_MULTI_POINT;
            builder.put(gc.getName(), got);

            gc = GeoMultiLineString.class;
            got = GEO_MULTI_LINESTRING;
            builder.put(gc.getName(), got);

            gc = GeoMultiPolygon.class;
            got = GEO_MULTI_POLYGON;
            builder.put(gc.getName(), got);

            sSubTypes = builder.build();
        } // end of class static initialization.

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * Codec for this {@code GeoObject}-subtype.
         */
        private final ICodec mCodec;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        private GeoObjectType(final ICodec codec)
        {
            mCodec = codec;
        } // end of GeoObjectType(ICodec)

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Get Methods.
        //

        /**
         * Returns geometry type's associated codec.
         * @return geometry type's associated codec.
         */
        private ICodec codec()
        {
            return (mCodec);
        } // end of codec()

        /**
         * Returns geometry object type enum value for given
         * class. Returns {@code null} if geometry object class
         * is not supported.
         * @param gc geometry object class.
         * @return geometry object type for given class.
         */
        @Nullable
        private static GeoObjectType findType(final Class<? extends GeoObject> gc)
        {
            return (sSubTypes.get(gc.getName()));
        } // end of findType(Class)

        //
        // end of Get Methods.
        //-------------------------------------------------------
    } // end of enum GeoObjectType

//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Default maximum collection size is {@value}.
     */
    public static final int DEFAULT_MAXIMUM_SIZE = 512;

    /**
     * If a maximum geo collection size argument &le; zero, then
     * an {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String ZERO_MINUS_SIZE = "maxSize <= 0";

    /**
     * If an input buffer contains an invalid {@code GeoCircle},
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoCollection decode failure";

    /**
     * If {@code GeoCollection} size is &lt; zero or &gt;
     * {@link #DEFAULT_MAXIMUM_SIZE}, then a {@code DecodeException} is
     * thrown with message {@value}.
     */
    public static final String INVALID_SIZE =
        "collection size (%,d) outside limit ([0, %,d])";

    /**
     * If a given geometry collection contains a {@code null},
     * then an {@code EncodeException} is thrown with message
     * {@value}.
     */
    public static final String NULL_GEOOBJECT =
        "collection contains null value";

    /**
     * If a given geometry collection contains an unsupported
     * geometry type, then an {@code EncodeException} is thrown
     * with message {@value}.
     */
    public static final String UNSUPPORTED_GEOOBJECT =
        "%s not supported";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton geo collection codec with default maximum size.
     */
    private static final GeoCollectionCodec sDefaultCodec =
        new GeoCollectionCodec(DEFAULT_MAXIMUM_SIZE);

    /**
     * {@code GeoObjectType} codec.
     */
    private static final EnumCodec<GeoObjectType> sObjectTypeCodec =
        EnumCodec.getCodec(GeoObjectType.class);

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * {@code GeoCollection} may contain at most this many
     * geometry objects.
     */
    private final int mMaxSize;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Create a new geo collection instance for given maximum
     * allowed collection size.
     * @param maxSize codec accepts collections that are at most
     * this many elements.
     */
    private GeoCollectionCodec(final int maxSize)
    {
        mMaxSize = maxSize;
    } // end of GeoCollectionCodec(int)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoCollection} value decoded from input
     * buffer.
     * @param buffer contains encoded {@code GeoCollection}
     * value.
     * @return decoded {@code GeoCollection} instance.
     * @throws DecodeException
     * if encoded {@code GeoCollection} is invalid.
     */
    @Override
    public GeoCollection decode(final EfsInputBuffer buffer)
    {
        final GeoCollection.Builder builder =
            GeoCollection.builder();
        final int size;
        int index;
        GeoObjectType got;

        // 1. Decode GeoObject fields.
        super.decode(buffer, builder);

        // 2. Get number of geo objects.
        size = buffer.getInt();

        // 3. Is this collection size within acceptable limits?
        if (size < 0 || size > mMaxSize)
        {
            // No.
            throw (
                new DecodeException(
                    String.format(
                        INVALID_SIZE, size, mMaxSize)));
        }

        // 4. Decode each geo object in turn.
        for (index = 0; index < size; ++index)
        {
            // 4.1. Decode geometry object type.
            got = sObjectTypeCodec.decode(buffer);

            // 4.2. Use object type to decode object.
            builder.add(
                (GeoObject) (got.codec()).decode(buffer));
        }

        return (builder.build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoCollection.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoCollection} value to given buffer
     * returning output buffer.
     * @param value {@code GeoCollection} value to be encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    @SuppressWarnings ("unchecked")
    public EfsOutputBuffer encode(final GeoCollection value,
                                  final EfsOutputBuffer buffer)
    {
        final GeoObject[] geometries = value.geometries;
        final int size = geometries.length;
        int index;
        Class<? extends GeoObject> gc;
        GeoObjectType got;

        // 1. Is this collection within acceptable limits?
        if (size > mMaxSize)
        {
            // No.
            throw (
                new EncodeException(
                    String.format(
                        INVALID_SIZE, size, mMaxSize)));
        }

        // 2. Encode GeoObject fields.
        super.encode(value, buffer);

        // 3. Encode number of geo objects.
        buffer.putInt(size);

        // 4. Encode each geo object in turn.
        for (index = 0; index < size; ++index)
        {
            // 3.1. Is this a supported geometry object?
            gc = geometries[index].getClass();
            got = GeoObjectType.findType(gc);

            if (got == null)
            {
                // No.
                throw (
                    new EncodeException(
                        String.format(
                            UNSUPPORTED_GEOOBJECT,
                            gc.getName())));
            }

            // 3.2. Encode object type and then the object
            //      itself.
            sObjectTypeCodec.encode(got, buffer);
            (got.codec()).encode(geometries[index], buffer);
        }

        return (buffer);
    } // end of encode(GeoCollection, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoCollection} codec using
     * {@link #DEFAULT_MAXIMUM_SIZE default maximum size}.
     * @return {@code GeoCollection} codec using default
     * maximum size.
     */
    public static GeoCollectionCodec getCodec()
    {
        return (sDefaultCodec);
    } // end of getCodec()

    /**
     * Returns {@code GeoCollection} codec for given maximum
     * allowed geo collection size.
     * @param maxSize maximum allowed geo collection size.
     * @return {@code GeoCollection} codec with given maximum
     * size.
     * @throws IllegalArgumentException
     * if {@code maxSize} &le; zero.
     */
    public static GeoCollectionCodec getCodec(final int maxSize)
    {
        if (maxSize <= 0)
        {
            throw (
                new IllegalArgumentException(ZERO_MINUS_SIZE));
        }

        return (new GeoCollectionCodec(maxSize));
    } // end of getCodec(int)

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoCollectionCodec
