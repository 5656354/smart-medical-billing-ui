package cn.edu.hebeu.smbp.controller.m4;

import cn.edu.hebeu.smbp.common.result.Result;
import static cn.edu.hebeu.smbp.common.security.SecurityContextUtil.*;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;
import java.math.*;
import java.time.*;
import java.util.*;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import cn.edu.hebeu.smbp.service.impl.m4.VisitHistoryService;
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/visits")
public class HistoryController {
    private final VisitHistoryService visits;
    /**
     * 方法描述: 读取有权查阅的病历及版本
     * @param id 目标记录编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('DOCTOR','PATIENT')")
    public Result<?> history(@PathVariable long id){return Result.ok(visits.history(id));}
}
