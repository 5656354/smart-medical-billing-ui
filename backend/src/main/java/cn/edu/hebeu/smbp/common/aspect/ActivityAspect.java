package cn.edu.hebeu.smbp.common.aspect;

import cn.edu.hebeu.smbp.common.exception.BizException;
import cn.edu.hebeu.smbp.common.result.Result;
import cn.edu.hebeu.smbp.common.aspect.AntiRepeat;
import static cn.edu.hebeu.smbp.common.security.SecurityContextUtil.*;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;
import java.math.*;
import java.time.*;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import cn.edu.hebeu.smbp.vo.m1.LoginVO;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.web.context.request.*;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.stereotype.Component;

/** 记录接口动作和结果。绝不存请求体、令牌、姓名或查询参数。 */
@Aspect
@lombok.extern.slf4j.Slf4j
@Component
@RequiredArgsConstructor
public class ActivityAspect {
    private final JdbcTemplate db;
    public static final Map<String,String> SCOPE = Map.of(
        "/api/v1/reports/admin-export","EXPORT", "/api/v1/reports/cashier-export","EXPORT",
        "/api/v1/billing/refund","REFUND", "/api/v1/finance/reversal","REFUND",
        "/api/v1/cards/{cardId}/cancel","CANCEL_CARD", "/api/v1/medicines/{drugId}/adjust","ADJUST",
        "/api/v1/clinic/drugs/{id}/out","ADJUST", "/api/v1/clinic/patients/{id}/identity","IDENTITY",
        "/api/v1/finance/close","CLOSING", "/api/v1/insights/insurance.xlsx","EXPORT");

    @Around("within(cn.edu.hebeu.smbp.controller..*) && @within(org.springframework.web.bind.annotation.RestController)")
    public Object record(ProceedingJoinPoint call) throws Throwable {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes ctx)) return call.proceed();
        var request=ctx.getRequest();
        var actor=getCurrentUserOrNull();
        Long user=actor==null?null:actor.getUserId();
        String role=actor==null?null:actor.getRoleCode();
        String path=String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        String resource=SCOPE.get(path);
        int code=1099;
        try {
            if(resource!=null && role!=null && Long.valueOf(1L).equals(db.queryForObject(
                    "SELECT COUNT(*) FROM role_restriction WHERE role_code=? AND resource=?",
                    Long.class,role,resource))) throw new BizException(FORBIDDEN,"该角色的此项操作已被限制");
            Object response=call.proceed();
            code=0;
            if(response instanceof Result<?> r && r.getData() instanceof LoginVO login) {
                user=login.userId();
                role=login.roleCode();
            }
            return response;
        } catch(BizException e) {
            code=e.getErrorCode().getCode();
            throw e;
        } finally {
            String action=request.getMethod()+" "+path;
            var ids=request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            if(ids instanceof Map<?,?> params) for(var v:params.values())
                if(v.toString().matches("[0-9]{1,19}")) action+=" #"+v;
            try {
                db.update("INSERT INTO activity_log(user_id,role_code,action,result_code) VALUES(?,?,?,?)",
                        user,role,action,code);
            } catch (org.springframework.dao.DataAccessException ex) {
                // 账务可能已经提交。保留脱敏审计备份，避免误报交易失败引导用户二次缴费。
                log.error("审计写入失败 user={} role={} action={} code={}",user,role,action,code);
            }
        }
    }
}
