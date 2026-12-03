package info.unterrainer.commons.serialization.jsonmapper;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.function.Consumer;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.fasterxml.jackson.databind.introspect.AnnotatedClass;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.fasterxml.jackson.databind.type.TypeFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class JsonMapper {

	public static final String DATETIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSSZ";

	ObjectMapper objectMapper;

	public static JsonMapper create() {
		JsonMapper s = new JsonMapper();
		s.objectMapper = new ObjectMapper();

		// DateTime serialization and deserialization.
		s.objectMapper.registerModule(new JavaTimeModule());
		s.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
		DateFormat df = new SimpleDateFormat(DATETIME_PATTERN);
		s.objectMapper.setDateFormat(df);

		// Ignore unknown properties when deserializing (field in string but not in
		// object).
		s.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

		// Ignore null-values when serializing.
		s.objectMapper.setSerializationInclusion(Include.NON_NULL);

		// Enable Lombok fluent and chained accessors.
		s.objectMapper.setAnnotationIntrospector(new JacksonAnnotationIntrospector() {

			private static final long serialVersionUID = -5794892113646125154L;

			@Override
			public JsonPOJOBuilder.Value findPOJOBuilderConfig(final AnnotatedClass ac) {
				if (ac.hasAnnotation(JsonPOJOBuilder.class))
					return super.findPOJOBuilderConfig(ac);
				return new JsonPOJOBuilder.Value("build", "");
			}
		});

		return s;
	}

	/**
	 * Reads a value that names no constant of its enum as {@code null} instead of
	 * failing the whole document, and tells the listener about each one.
	 * <p>
	 * Meant for a client reading what a newer server sends: a constant added on
	 * the server would otherwise make every document that carries it unreadable
	 * until the client is updated. Leave it off where an unknown value is an
	 * error the sender has to hear about, such as a server reading a request.
	 *
	 * @param listener called for every value read as {@code null}; may be
	 *                 {@code null}
	 * @return this mapper
	 */
	public JsonMapper readUnknownEnumValuesAsNull(final Consumer<UnknownEnumValue> listener) {
		objectMapper.addHandler(new DeserializationProblemHandler() {

			@Override
			public Object handleWeirdStringValue(final DeserializationContext ctxt, final Class<?> targetType,
					final String valueToConvert, final String failureMsg) throws IOException {
				return unknown(ctxt, targetType, valueToConvert);
			}

			@Override
			public Object handleWeirdNumberValue(final DeserializationContext ctxt, final Class<?> targetType,
					final Number valueToConvert, final String failureMsg) throws IOException {
				return unknown(ctxt, targetType, String.valueOf(valueToConvert));
			}

			private Object unknown(final DeserializationContext ctxt, final Class<?> targetType, final String value) {
				if (!targetType.isEnum())
					return NOT_HANDLED;
				if (listener != null)
					listener.accept(new UnknownEnumValue(targetType, value,
							ctxt.getParser().getParsingContext().pathAsPointer().toString()));
				return null;
			}
		});
		return this;
	}

	public TypeFactory getTypeFactory() {
		return objectMapper.getTypeFactory();
	}

	public <T> String toStringFrom(final T sourceObject) {
		try {
			return objectMapper.writeValueAsString(sourceObject);
		} catch (JsonProcessingException e) {
			throw new info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonProcessingException(
					e.getMessage(), e);
		}
	}

	public String toStringFrom(final JsonNode root) {
		try {
			return objectMapper.writeValueAsString(root);
		} catch (JsonProcessingException e) {
			throw new info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonProcessingException(
					e.getMessage(), e);
		}
	}

	public <T> T fromStringTo(final Class<T> targetClass, final String sourceJson) {
		try {
			return objectMapper.readValue(sourceJson, targetClass);
		} catch (JsonMappingException e) {
			throw new info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonMappingException(e.getMessage(),
					e);
		} catch (JsonProcessingException e) {
			throw new info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonProcessingException(
					e.getMessage(), e);
		}
	}

	public <T> T fromStringTo(final JavaType targetClass, final String sourceJson) {
		try {
			return objectMapper.readValue(sourceJson, targetClass);
		} catch (JsonMappingException e) {
			throw new info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonMappingException(e.getMessage(),
					e);
		} catch (JsonProcessingException e) {
			throw new info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonProcessingException(
					e.getMessage(), e);
		}
	}

	public JsonNode toTreeFrom(final String sourceJson) {
		try {
			return objectMapper.readTree(sourceJson);
		} catch (JsonProcessingException e) {
			throw new info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonProcessingException(
					e.getMessage(), e);
		}
	}

	public <T> JsonNode toTreeFrom(final T sourceObject) {
		return objectMapper.valueToTree(sourceObject);
	}

	/**
	 * Traverses the objects' nodes using your commands and returns the resulting
	 * value as string.
	 * <p>
	 * Use '.' to delimit the levels of depth (e.g.: 'parent.sub.name') Use '#'
	 * followed by an index to pick a specific item from an array (e.g.:
	 * 'parent.#2.name')
	 *
	 * @param sourceJson       the JSON to parse as a string representation
	 * @param traversalCommand the command
	 * @return the value as string
	 */
	public String traverse(final String sourceJson, final String traversalCommand) {
		JsonNode current = toTreeFrom(sourceJson);
		String[] commands = traversalCommand.split("\\.");
		for (String cmd : commands) {
			if (cmd.startsWith("#")) {
				cmd = cmd.substring(1);
				current = current.get(Integer.parseInt(cmd));
				continue;
			}
			current = current.path(cmd);
		}
		return current.asText();
	}
}
