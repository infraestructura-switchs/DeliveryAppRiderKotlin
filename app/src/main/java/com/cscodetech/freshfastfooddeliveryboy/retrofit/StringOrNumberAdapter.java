package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;

/**
 * Gson String fields used to receive quoted values from PHP. After order_products,
 * some numbers may arrive unquoted; this keeps both shapes working.
 */
public final class StringOrNumberAdapter extends TypeAdapter<String> {

    @Override
    public void write(JsonWriter out, String value) throws IOException {
        out.value(value);
    }

    @Override
    public String read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        switch (token) {
            case NULL:
                in.nextNull();
                return null;
            case BOOLEAN:
                return Boolean.toString(in.nextBoolean());
            case NUMBER:
            case STRING:
                return in.nextString();
            default:
                in.skipValue();
                return null;
        }
    }
}
