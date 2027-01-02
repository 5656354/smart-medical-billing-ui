package cn.edu.hebeu.smbp.controller.m2;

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

import cn.edu.hebeu.smbp.service.impl.m2.CalendarService;
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/schedules")
public class CalendarController {
    private final CalendarService calendar;
    /**
     * 方法描述: 按日期及当前身份查询排班
     * @param start 起始日期
     * @param end 截止日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/calendar")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR')")
    public Result<?> calendar(@RequestParam LocalDate start,@RequestParam LocalDate end){
        return Result.ok(calendar.range(start,end));
    }
}
