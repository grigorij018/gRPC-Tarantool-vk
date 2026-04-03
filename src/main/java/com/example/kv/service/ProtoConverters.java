package com.example.kv.service;

import com.example.kv.model.KvTuple;
import com.example.kv.proto.RangeResponse;
import com.google.protobuf.ByteString;
import com.google.protobuf.BytesValue;

final class ProtoConverters {

    private ProtoConverters() {
    }

    static byte[] unwrapNullableValue(boolean hasValue, BytesValue value) {
        return hasValue ? value.getValue().toByteArray() : null;
    }

    static BytesValue wrapNullableValue(byte[] value) {
        return value == null ? null : BytesValue.of(ByteString.copyFrom(value));
    }

    static RangeResponse toRangeResponse(KvTuple tuple) {
        RangeResponse.Builder builder = RangeResponse.newBuilder().setKey(tuple.key());
        BytesValue wrapped = wrapNullableValue(tuple.value());
        if (wrapped != null) {
            builder.setValue(wrapped);
        }
        return builder.build();
    }
}
