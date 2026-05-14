package cn.iocoder.yudao.framework.common.util.json;

import com.fasterxml.jackson.core.type.TypeReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class JsonUtilsTest {

    @Test
    public void testToJsonString_ignoresNullProperties() {
        String json = JsonUtils.toJsonString(new NullFieldBean());

        assertTrue(json.contains("\"present\":\"value\""));
        assertFalse(json.contains("missing"));
    }

    @Test
    public void testParseObject_typeReference_returnsNullForEmptyText() {
        assertNull(JsonUtils.parseObject(null, new TypeReference<NullFieldBean>() {}));
        assertNull(JsonUtils.parseObject("", new TypeReference<NullFieldBean>() {}));
    }

    private static class NullFieldBean {

        private final String present = "value";
        private final String missing = null;

        public String getPresent() {
            return present;
        }

        public String getMissing() {
            return missing;
        }

    }

}
