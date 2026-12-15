package com.inspoworks.ats.api.base.util;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JsonStringDeserializer extends JsonDeserializer<String> {

	private static final ObjectMapper objectMapper = new ObjectMapper();

	@Override
	public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
		JsonToken currentToken = p.getCurrentToken();
		
		if (currentToken == JsonToken.VALUE_STRING) {
			// If it's already a string, return it as-is
			return p.getText();
		} else if (currentToken == JsonToken.VALUE_NULL) {
			// If it's null, return null
			return null;
		} else {
			// If it's an object or array, convert it to JSON string
			Object value = p.readValueAs(Object.class);
			return objectMapper.writeValueAsString(value);
		}
	}
}
