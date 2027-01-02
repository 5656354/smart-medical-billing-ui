package cn.edu.hebeu.smbp.controller.m6;

import cn.edu.hebeu.smbp.common.aspect.AntiRepeat;
import cn.edu.hebeu.smbp.common.result.Result;
import cn.edu.hebeu.smbp.service.impl.m6.TenderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/billing/tenders")
public class TenderController {
    private final TenderService tenders;

    /**
     * 方法描述: 按权限查看预收记录或缴费拆分
     * @param payId 缴费单编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping
    @PreAuthorize("hasAnyRole('CASHIER','PATIENT','FINANCE','ADMIN')")
    public Result<?> list(@RequestParam(required=false) Long payId) {
        return Result.ok(tenders.list(payId));
    }

    /**
     * 方法描述: 核实本地入账及退费状态
     * @param bizType 业务类型
     * @param bizId 业务单编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/status")
    @PreAuthorize("hasAnyRole('CASHIER','PATIENT')")
    public Result<?> status(@RequestParam int bizType, @RequestParam long bizId) {
        return Result.ok(tenders.status(bizType,bizId));
    }

    /**
     * 方法描述: 收取预收款或结清尾款
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping
    @PreAuthorize("hasAnyRole('CASHIER','PATIENT')")
    @AntiRepeat(biz="tender",key="#req.requestId")
    public Result<?> pay(@Valid @RequestBody TenderService.Submit req) {
        return Result.ok(tenders.collect(req));
    }

    /**
     * 方法描述: 核销尚未结算的预收款
     * @param id 目标记录编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/{id}/void")
    @PreAuthorize("hasRole('CASHIER')")
    @AntiRepeat(biz="tender-void",key="#id")
    public Result<?> cancel(@PathVariable long id) {
        tenders.cancel(id);
        return Result.ok();
    }
}
