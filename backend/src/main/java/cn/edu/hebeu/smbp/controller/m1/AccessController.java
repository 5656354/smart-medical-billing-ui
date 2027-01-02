package cn.edu.hebeu.smbp.controller.m1;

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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import cn.edu.hebeu.smbp.service.impl.m1.AccessService;
@RequiredArgsConstructor
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/v1/access")
public class AccessController {
    private final AccessService access;
    /**
     * 方法描述: 查询账号和所属角色
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/users")
    public Result<?> users(){return Result.ok(access.users());}
    /**
     * 方法描述: 查询最近的脱敏请求记录
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/activity")
    public Result<?> logs(){return Result.ok(access.logs());}
    /**
     * 方法描述: 列出敏感操作限制
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/restrictions")
    public Result<?> rules(){return Result.ok(access.restrictions());}
    /**
     * 方法描述: 修改其他账号的登录名
     * @param id 目标记录编号
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PutMapping("/users/{id}")
    @AntiRepeat(biz="user-rename",key="#id")
    public Result<?> rename(@PathVariable long id,@Valid @RequestBody AccessService.Rename req){
        access.rename(id,req); return Result.ok();
    }
    /**
     * 方法描述: 调整角色的敏感操作限制
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PutMapping("/restrictions")
    @AntiRepeat(biz="permission",key="#req.role + #req.resource")
    public Result<?> permission(@Valid @RequestBody AccessService.Restriction req){
        access.restrict(req); return Result.ok();
    }
}
