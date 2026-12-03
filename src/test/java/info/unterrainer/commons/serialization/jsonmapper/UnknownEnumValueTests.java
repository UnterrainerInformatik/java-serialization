package info.unterrainer.commons.serialization.jsonmapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import info.unterrainer.commons.serialization.jsonmapper.exceptions.JsonMappingException;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

public class UnknownEnumValueTests {

	public enum Unit {
		WATT, KELVIN
	}

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	@SuperBuilder(toBuilder = true)
	public static class ItemJson {
		private Long id;
		private Unit unit;
	}

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	@SuperBuilder(toBuilder = true)
	public static class ListJson {
		private List<ItemJson> entries;
	}

	private static final String LIST = "{\"entries\":[{\"id\":1,\"unit\":\"WATT\"},{\"id\":2,\"unit\":\"HERTZ\"},{\"id\":3,\"unit\":7}]}";

	@Test
	public void anUnknownValueFailsTheDocumentByDefault() {
		assertThatThrownBy(() -> JsonMapper.create().fromStringTo(ListJson.class, LIST))
				.isInstanceOf(JsonMappingException.class);
	}

	@Test
	public void anUnknownValueIsReadAsNullAndReported() {
		List<UnknownEnumValue> seen = new ArrayList<>();
		ListJson result = JsonMapper.create().readUnknownEnumValuesAsNull(seen::add).fromStringTo(ListJson.class, LIST);

		assertThat(result.getEntries()).hasSize(3);
		assertThat(result.getEntries().get(0).getUnit()).isEqualTo(Unit.WATT);
		assertThat(result.getEntries().get(1).getId()).isEqualTo(2L);
		assertThat(result.getEntries().get(1).getUnit()).isNull();
		assertThat(result.getEntries().get(2).getUnit()).isNull();
		assertThat(seen).containsExactly(new UnknownEnumValue(Unit.class, "HERTZ", "/entries/1/unit"),
				new UnknownEnumValue(Unit.class, "7", "/entries/2/unit"));
	}

	@Test
	public void aListenerIsOptional() {
		ListJson result = JsonMapper.create().readUnknownEnumValuesAsNull(null).fromStringTo(ListJson.class, LIST);
		assertThat(result.getEntries().get(1).getUnit()).isNull();
	}

	@Test
	public void otherMalformedValuesStillFail() {
		assertThatThrownBy(() -> JsonMapper.create()
				.readUnknownEnumValuesAsNull(null)
				.fromStringTo(ItemJson.class, "{\"id\":\"two\",\"unit\":\"WATT\"}"))
				.isInstanceOf(JsonMappingException.class);
	}
}
