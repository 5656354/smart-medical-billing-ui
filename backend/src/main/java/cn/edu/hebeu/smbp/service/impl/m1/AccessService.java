package cn.edu.hebeu.smbp.service.impl.m1;

import cn.edu.hebeu.smbp.common.exception.BizException;
import static cn.edu.hebeu.smbp.common.security.SecurityContextUtil.*;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;
import java.math.*;
import java.time.*;
import java.util.*;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import cn.edu.hebeu.smbp.common.aspect.ActivityAspect;
@Service
@RequiredArgsConstructor
public class AccessService {
    private final JdbcTemplate db;
    private final AuthCache cache;

    public record Restriction(@Pattern(regexp="CASHIER|PHARMACIST|FINANCE") @NotNull String role,
                              @NotBlank String resource, boolean blocked) {}
    public record Rename(@Pattern(regexp="[A-Za-z0-9_.-]{3,50}") @NotNull String username) {}
    /**
     * 方法描述: 查询账号和所属角色
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> users(){
        return db.queryForList("""
          SELECT u.user_id AS userId, u.username, u.status, r.role_code AS roleCode,
                 e.emp_id AS empId, e.emp_no AS empNo FROM sys_user u
          JOIN sys_role r ON r.role_id=u.role_id LEFT JOIN employee e ON e.user_id=u.user_id
          ORDER BY u.user_id DESC
          """);
    }
    /**
     * 方法描述: 查询最近的脱敏请求记录
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> logs(){
        return db.queryForList("SELECT log_id AS id,user_id AS userId,role_code AS roleCode,action,result_code AS code,logged_at AS createdAt FROM activity_log ORDER BY log_id DESC LIMIT 500");
    }
    /**
     * 方法描述: 列出敏感操作限制
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> restrictions(){
        return db.queryForList("SELECT role_code AS role,resource FROM role_restriction");
    }
    /**
     * 方法描述: 修改其他账号的登录名
     * @param id 目标记录编号
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void rename(long id,Rename req){
        if(id==getCurrentUserId()) throw new BizException(BIZ_RULE_INVALID,"不能修改自己的登录名");
        if(db.update("UPDATE sys_user SET username=? WHERE user_id=?",req.username(),id)!=1)
            throw new BizException(NOT_FOUND);
        cache.evictAfterCommit(id);
    }
    /**
     * 方法描述: 调整指定角色的敏感操作限制
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void restrict(Restriction req){
        if(!ActivityAspect.SCOPE.containsValue(req.resource())) throw new BizException(PARAM_INVALID);
        if(req.blocked()) db.update("INSERT IGNORE INTO role_restriction VALUES(?,?)",req.role(),req.resource());
        else db.update("DELETE FROM role_restriction WHERE role_code=? AND resource=?",req.role(),req.resource());
    }
}
