package cn.iocoder.yudao.module.bpm.convert.task;

import cn.iocoder.yudao.module.bpm.controller.admin.definition.vo.process.BpmProcessDefinitionRespVO;
import cn.iocoder.yudao.module.bpm.dal.dataobject.definition.BpmProcessDefinitionInfoDO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BpmProcessInstanceConvertTest {

    @Test
    public void testCopyTo_preservesRuntimeDefinitionFieldsAndMapsMetaInfo() {
        BpmProcessDefinitionInfoDO from = BpmProcessDefinitionInfoDO.builder()
                .id(10L)
                .modelType(21)
                .icon("icon")
                .description("desc")
                .formType(31)
                .formId(41L)
                .formConf("conf")
                .formFields(List.of("field"))
                .visible(false)
                .sort(51L)
                .build();
        BpmProcessDefinitionRespVO to = new BpmProcessDefinitionRespVO();
        to.setId("process-id");
        to.setVersion(3);
        to.setName("name");
        to.setKey("key");
        to.setCategoryName("category");
        to.setFormName("form");
        to.setSuspensionState(2);
        to.setDeploymentTime(LocalDateTime.of(2025, 1, 1, 0, 0));
        to.setBpmnXml("<xml />");

        BpmProcessInstanceConvert.INSTANCE.copyTo(from, to);

        assertEquals("process-id", to.getId());
        assertEquals(21, to.getType());
        assertEquals(21, to.getModelType());
        assertEquals("icon", to.getIcon());
        assertEquals("desc", to.getDescription());
        assertEquals(31, to.getFormType());
        assertEquals(41L, to.getFormId());
        assertEquals("conf", to.getFormConf());
        assertEquals(List.of("field"), to.getFormFields());
        assertFalse(to.getVisible());
        assertEquals(51L, to.getSort());
        assertEquals(3, to.getVersion());
        assertEquals("name", to.getName());
        assertEquals("key", to.getKey());
        assertEquals("category", to.getCategoryName());
        assertEquals("form", to.getFormName());
        assertEquals(2, to.getSuspensionState());
        assertEquals(LocalDateTime.of(2025, 1, 1, 0, 0), to.getDeploymentTime());
        assertEquals("<xml />", to.getBpmnXml());
    }

}
