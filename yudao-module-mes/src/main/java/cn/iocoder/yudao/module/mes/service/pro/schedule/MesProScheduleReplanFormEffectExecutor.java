package cn.iocoder.yudao.module.mes.service.pro.schedule;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.module.bpm.formcenter.model.BusinessActionContext;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormActionInstance;
import cn.iocoder.yudao.module.bpm.formcenter.model.FormControlledActionApprovalOutcome;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectExecutor;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectPrecheck;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormBusinessEffectResult;
import cn.iocoder.yudao.module.bpm.formcenter.service.FormControlledActionLifecycleAdapter;
import cn.iocoder.yudao.module.mes.controller.admin.pro.schedule.vo.MesProAutoScheduleReplanReqVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MesProScheduleReplanFormEffectExecutor
        implements FormBusinessEffectExecutor, FormControlledActionLifecycleAdapter {

    public static final String EXECUTOR_CODE = "MES_SCHEDULE_REPLAN";
    static final String OBJECT_TYPE = "SCHEDULE_REPLAN_SCOPE";
    static final String ACTION_CODE = "REPLAN";
    static final String OBJECT_STATE = "READY";
    private static final String LIFECYCLE_CONTEXT_ERROR =
            "MES_SCHEDULE_REPLAN lifecycle adapter only accepts MES SCHEDULE_REPLAN_SCOPE REPLAN actions";

    private final MesProAutoScheduleService autoScheduleService;

    public MesProScheduleReplanFormEffectExecutor(MesProAutoScheduleService autoScheduleService) {
        this.autoScheduleService = autoScheduleService;
    }

    @Override
    public String getExecutorCode() {
        return EXECUTOR_CODE;
    }

    @Override
    public FormBusinessEffectResult execute(FormActionInstance instance, String idempotencyKey) {
        if (!supports(instance)) {
            return FormBusinessEffectResult.failure(
                    "MES_SCHEDULE_REPLAN executor only accepts MES SCHEDULE_REPLAN_SCOPE REPLAN actions");
        }
        try {
            MesProAutoScheduleReplanReqVO reqVO = toRequest(instance);
            autoScheduleService.replanApplyAfterApproval(reqVO);
            return FormBusinessEffectResult.success(scopeKey(reqVO.getScheduleOrderIds()));
        } catch (RuntimeException ex) {
            return FormBusinessEffectResult.failure(ex.getMessage());
        }
    }

    @Override
    public boolean supports(FormActionInstance instance) {
        BusinessActionContext context = instance == null ? null : instance.getBusinessContext();
        return context != null
                && "MES".equals(context.getSystemCode())
                && OBJECT_TYPE.equals(context.getObjectType())
                && ACTION_CODE.equals(context.getActionCode())
                && OBJECT_STATE.equals(context.getObjectState());
    }

    @Override
    public FormBusinessEffectPrecheck preflight(FormActionInstance instance) {
        if (!supports(instance)) {
            return FormBusinessEffectPrecheck.fail(LIFECYCLE_CONTEXT_ERROR);
        }
        try {
            validateScopeMatchesContext(instance);
            toRequest(instance);
            return FormBusinessEffectPrecheck.pass();
        } catch (RuntimeException ex) {
            return FormBusinessEffectPrecheck.fail(ex.getMessage());
        }
    }

    @Override
    public void onPendingApprovalStarted(FormActionInstance instance) {
        if (!supports(instance)) {
            throw new IllegalArgumentException(LIFECYCLE_CONTEXT_ERROR);
        }
        validateScopeMatchesContext(instance);
    }

    @Override
    public void onPendingApprovalClosed(FormActionInstance instance, FormControlledActionApprovalOutcome outcome,
            String reason) {
        if (outcome == null) {
            throw new IllegalArgumentException("MES_SCHEDULE_REPLAN lifecycle outcome is required");
        }
        if (!supports(instance)) {
            throw new IllegalArgumentException(LIFECYCLE_CONTEXT_ERROR);
        }
    }

    private MesProAutoScheduleReplanReqVO toRequest(FormActionInstance instance) {
        Map<String, Object> formData = instance.getFormData();
        MesProAutoScheduleReplanReqVO reqVO = new MesProAutoScheduleReplanReqVO();
        reqVO.setScheduleOrderIds(requiredScheduleOrderIds(formData));
        reqVO.setStartTime(requiredStartTime(formData));
        reqVO.setRuntimeCapacityBasis(requiredString(formData, "runtimeCapacityBasis"));
        reqVO.setPreserveManualLockedTasks(optionalBoolean(formData, "preserveManualLockedTasks"));
        reqVO.setCalendarContextToken(requiredString(formData, "calendarContextToken"));
        reqVO.setReason(StrUtil.blankToDefault(optionalString(formData, "reason"),
                instance.getBusinessContext() == null ? null : instance.getBusinessContext().getReason()));
        return reqVO;
    }

    private void validateScopeMatchesContext(FormActionInstance instance) {
        String objectId = instance.getBusinessContext() == null ? null : instance.getBusinessContext().getObjectId();
        if (StrUtil.isBlank(objectId)) {
            throw new IllegalArgumentException("Missing schedule replan scope objectId");
        }
        String formScope = scopeKey(requiredScheduleOrderIds(instance.getFormData()));
        if (!objectId.equals(formScope)) {
            throw new IllegalArgumentException("SCHEDULE_REPLAN_SCOPE objectId must match sorted scheduleOrderIds");
        }
    }

    private List<Long> requiredScheduleOrderIds(Map<String, Object> formData) {
        Object value = formData == null ? null : formData.get("scheduleOrderIds");
        if (!(value instanceof Collection<?> collection) || collection.isEmpty()) {
            throw new IllegalArgumentException("Missing schedule replan form field: scheduleOrderIds");
        }
        return collection.stream()
                .map(this::toLong)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private LocalDateTime requiredStartTime(Map<String, Object> formData) {
        Object value = formData == null ? null : formData.get("startTime");
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }
        String text = value == null ? null : String.valueOf(value);
        if (StrUtil.isBlank(text)) {
            throw new IllegalArgumentException("Missing schedule replan form field: startTime");
        }
        return LocalDateTime.parse(text);
    }

    private String requiredString(Map<String, Object> formData, String key) {
        String text = optionalString(formData, key);
        if (StrUtil.isBlank(text)) {
            throw new IllegalArgumentException("Missing schedule replan form field: " + key);
        }
        return text;
    }

    private String optionalString(Map<String, Object> formData, String key) {
        Object value = formData == null ? null : formData.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private Boolean optionalBoolean(Map<String, Object> formData, String key) {
        Object value = formData == null ? null : formData.get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value == null ? null : Boolean.valueOf(String.valueOf(value));
    }

    private Long toLong(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException("Missing schedule replan scheduleOrderId");
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }

    private String scopeKey(List<Long> scheduleOrderIds) {
        return scheduleOrderIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }
}
