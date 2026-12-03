package info.unterrainer.commons.serialization.jsonmapper;

import lombok.Value;

/**
 * A value the mapper read as {@code null} because the enum it was meant for has
 * no such constant (see {@link JsonMapper#readUnknownEnumValuesAsNull}).
 */
@Value
public class UnknownEnumValue {

	/**
	 * The enum the value was meant for.
	 */
	Class<?> enumClass;

	/**
	 * The value as it stood in the JSON.
	 */
	String value;

	/**
	 * Where it stood, as a JSON pointer (e.g. {@code /entries/3/unit}).
	 */
	String path;
}
