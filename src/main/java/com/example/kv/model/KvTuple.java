package com.example.kv.model;

import com.fasterxml.jackson.annotation.JsonFormat;

@JsonFormat(shape = JsonFormat.Shape.ARRAY)
public record KvTuple(String key, byte[] value) {
}
