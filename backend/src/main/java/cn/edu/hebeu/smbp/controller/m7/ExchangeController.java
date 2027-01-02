package cn.edu.hebeu.smbp.controller.m7;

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

import cn.edu.hebeu.smbp.service.impl.m7.ExchangeService;
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/exchange")
@PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
public class ExchangeController {
    private final ExchangeService exchange;
    private final cn.edu.hebeu.smbp.service.impl.m7.ClinicalExchangeService clinical;

    /**
     * 方法描述: 凭挂号单或卡号定位脱敏档案
     * @param refNo 本地凭证号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/his/patient")
    @PreAuthorize("hasRole('CASHIER')")
    public Result<?> patient(@RequestParam String refNo){
        return Result.ok(clinical.lookup(refNo));
    }

    /**
     * 方法描述: 核实归属并接收外部检查结果
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/exam-result")
    @PreAuthorize("hasRole('DOCTOR')")
    @AntiRepeat(biz="exam-import",key="#form.network + #form.externalId")
    public Result<?> uploadResult(@RequestBody @Valid cn.edu.hebeu.smbp.service.impl.m7.ClinicalExchangeService.Report form){
        clinical.importReport(form);
        return Result.ok();
    }
    /**
     * 方法描述: 查看最近的外部回执处理状态
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping
    public Result<?> list(){return Result.ok(exchange.list());}
    /**
     * 方法描述: 按平台及外部流水号登记回执
     * @param event 外部回执
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping
    @AntiRepeat(biz="integration-event",key="#event.externalId")
    public Result<?> register(@RequestBody @Valid ExchangeService.Event event){
        exchange.register(event);return Result.ok();
    }
    /**
     * 方法描述: 重新比对外部回执与本地单据
     * @param id 目标记录编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/{id}/check")
    @AntiRepeat(biz="check-event",key="#id")
    public Result<?> check(@PathVariable long id){exchange.check(id);return Result.ok();}
    /**
     * 方法描述: 保存人工核对意见
     * @param id 目标记录编号
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/{id}/decision")
    @AntiRepeat(biz="complete-event",key="#id")
    public Result<?> decide(@PathVariable long id,@Valid @RequestBody ExchangeService.Decision form){
        exchange.decide(id,form);return Result.ok();
    }
}
