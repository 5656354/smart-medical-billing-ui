package cn.edu.hebeu.smbp.controller.m3;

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

import cn.edu.hebeu.smbp.service.impl.m3.IdentityService;
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/clinic/patients")
public class IdentityController {
    private final IdentityService identity;
    /**
     * 方法描述: 核对原证件后更正患者身份信息
     * @param id 目标记录编号
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PutMapping("/{id}/identity")
    @PreAuthorize("hasRole('CASHIER')")
    @AntiRepeat(biz="identity",key="#id")
    public Result<?> correct(@PathVariable long id,@Valid @RequestBody IdentityService.Correction req){
        identity.correct(id,req);return Result.ok();
    }
}
