package cn.edu.hebeu.smbp.controller.m5;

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

import cn.edu.hebeu.smbp.service.impl.m5.MedicineManageServiceImpl;
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/clinic/drugs")
public class OutController {
    private final MedicineManageServiceImpl drugs;
    public record Out(@Positive int quantity, @NotBlank @Size(max=160) String remark){}
    /**
     * 方法描述: 登记非处方出库并扣减库存
     * @param id 目标记录编号
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @PostMapping("/{id}/out")
    @PreAuthorize("hasRole('PHARMACIST')")
    @AntiRepeat(biz="out-stock",key="#id")
    public Result<?> out(@PathVariable long id,@Valid @RequestBody Out req){
        drugs.outbound(id,req.quantity(),req.remark(),getCurrentEmpId());return Result.ok();
    }
}
