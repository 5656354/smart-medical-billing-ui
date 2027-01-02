package cn.edu.hebeu.smbp.controller.m7;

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

import cn.edu.hebeu.smbp.service.impl.m7.AnalyticsService;
import com.alibaba.excel.EasyExcel;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/insights")
public class AnalyticsController {
    private final AnalyticsService insights;
    /**
     * 方法描述: 获取本人的费用及渠道估计
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/advice")
    @PreAuthorize("hasRole('PATIENT')")
    public Result<?> personal(){return Result.ok(insights.advice());}
    /**
     * 方法描述: 统计收入和挂号趋势及库存消耗
     * @param start 起始日期
     * @param end 截止日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    public Result<?> summary(@RequestParam LocalDate start,@RequestParam LocalDate end){
        return Result.ok(insights.summary(start,end));
    }
    /**
     * 方法描述: 查询医保分摊和退费流水
     * @param start 起始日期
     * @param end 截止日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 操作结果
     **/
    @GetMapping("/insurance")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    public Result<?> insurance(@RequestParam LocalDate start,@RequestParam LocalDate end){
        return Result.ok(insights.insurance(start,end));
    }
    /**
     * 方法描述: 导出医保核对工作簿
     * @param start 起始日期
     * @param end 截止日期
     * @param response 文件响应
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @GetMapping("/insurance.xlsx")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    public void export(@RequestParam LocalDate start,@RequestParam LocalDate end,HttpServletResponse response) throws IOException {
        var data=insights.insurance(start,end);
        var head=List.of("缴费单号","收款时间","总额","统筹","个人账户","自付","退费单号","退费时间").stream().map(List::of).toList();
        var keys=List.of("payNo","paidAt","total","fund","account","personal","refundNo","refundedAt");
        var rows=data.stream().map(r->keys.stream().map(k->{
            Object v=r.get(k);
            return v instanceof Number ? v : Objects.toString(v,"");
        }).toList()).toList();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition","attachment; filename=insurance.xlsx");
        EasyExcel.write(response.getOutputStream()).head(head).autoCloseStream(false).sheet("医保对账明细").doWrite(rows);
    }
}
