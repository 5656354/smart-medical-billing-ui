package cn.edu.hebeu.smbp.controller.m7;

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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import cn.edu.hebeu.smbp.service.impl.m7.FinanceService;
import cn.edu.hebeu.smbp.service.impl.m6.RefundService;
import cn.edu.hebeu.smbp.dto.m6.BillingForm;
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/finance")
@PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
public class FinanceController {
    private final FinanceService finance;
    private final RefundService refunds;
    /**
     * 方法描述: 查看交班及月结快照
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/closings")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','CASHIER')")
    public Result<?> history(){return Result.ok(finance.history());}
    /**
     * 方法描述: 计算交班或月结应核金额
     * @param day 核对日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/expected")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','CASHIER')")
    public Result<?> expected(@RequestParam LocalDate day){return Result.ok(finance.expected(day));}
    /**
     * 方法描述: 确认交班或月结快照
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/close")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE','CASHIER')")
    @AntiRepeat(biz="close-period",key="#form.day")
    public Result<?> closing(@RequestBody @Valid FinanceService.Close form){
        finance.close(form);return Result.ok();
    }
    /**
     * 方法描述: 查询外部账单核对记录
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/checks")
    public Result<?> checks(){return Result.ok(finance.differences());}
    /**
     * 方法描述: 比对导入流水并跟踪差异
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/checks")
    @AntiRepeat(biz="check-import",key="#form.source")
    public Result<?> reconcile(@RequestBody @Valid FinanceService.Import form){return Result.ok(finance.reconcile(form));}
    /**
     * 方法描述: 解析上传文件并比对差异
     * @param source 账单来源
     * @param file 对账文件
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping(value="/checks/file",consumes="multipart/form-data")
    @AntiRepeat(biz="check-import",key="#source")
    public Result<?> upload(@RequestParam String source,
                            @RequestParam("file") org.springframework.web.multipart.MultipartFile file){
        return Result.ok(finance.reconcile(cn.edu.hebeu.smbp.service.impl.m7.ReconciliationFile.parse(source,file)));
    }
    /**
     * 方法描述: 记录差异处理说明
     * @param id 目标记录编号
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/checks/{id}")
    @AntiRepeat(biz="check-resolution",key="#id")
    public Result<?> resolve(@PathVariable long id,@RequestBody @Valid FinanceService.Resolution form){
        finance.resolve(id,form);return Result.ok();
    }
    /**
     * 方法描述: 按原业务状态执行整单冲正
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/reversal")
    @PreAuthorize("hasRole('CASHIER')")
    @AntiRepeat(biz="refund",key="#form.payId")
    public Result<?> reversal(@RequestBody @Valid BillingForm.Refund form){
        String reason="错收冲正 · "+form.reason().strip();
        if(reason.length()>200)throw new BizException(PARAM_INVALID,"请精简冲正原因");
        return Result.ok(refunds.refund(new BillingForm.Refund(form.payId(),reason)));
    }
}
