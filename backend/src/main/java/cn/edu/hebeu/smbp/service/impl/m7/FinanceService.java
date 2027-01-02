package cn.edu.hebeu.smbp.service.impl.m7;

import cn.edu.hebeu.smbp.common.exception.BizException;
import static cn.edu.hebeu.smbp.common.security.SecurityContextUtil.*;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;
import java.math.*;
import java.time.*;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FinanceService {
    private final JdbcTemplate db;
    private final ReportService reports;

    public record Close(@NotNull LocalDate day, @NotNull @Digits(integer=12,fraction=2) BigDecimal actual,
                        @NotBlank @Size(max=220) String note) {}
    public record Row(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,64}") String refNo,
                      @NotNull @Digits(integer=11,fraction=2) BigDecimal amount) {}
    public record Import(@NotNull @Pattern(regexp="HIS|INSURANCE|PAYMENT") String source,
                         @NotEmpty @Size(max=500) List<@NotNull @Valid Row> rows){}
    public record Resolution(@Size(max=220) @NotBlank String note){}

    /**
     * 方法描述: 查看交班及月结快照
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> history() {
        Long emp=hasRole("CASHIER")?getCurrentEmpId():null;
        return db.queryForList("""
          SELECT period,kind,emp_id AS operatorId,total,actual,actual-total AS diff,note,created_at AS createdAt
          FROM closing WHERE ? IS NULL OR emp_id=? ORDER BY closing_id DESC LIMIT 300
          """,emp,emp);
    }
    /**
     * 方法描述: 计算交班或月结应核金额
     * @param day 核对日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public BigDecimal expected(LocalDate day) {
        if (hasRole("CASHIER")) return reports.daily(day,getCurrentEmpId()).summary().netIncome();
        var start=day.withDayOfMonth(1);
        return db.queryForObject("""
            SELECT (SELECT COALESCE(SUM(total_amount),0) FROM payment_order WHERE paid_at>=? AND paid_at<?)
             - (SELECT COALESCE(SUM(refund_amount),0) FROM refund_record WHERE refunded_at>=? AND refunded_at<?)
            """,BigDecimal.class,start,start.plusMonths(1),start,start.plusMonths(1));
    }

    /**
     * 方法描述: 确认交班或月结快照
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void close(Close form){
        boolean shift=hasRole("CASHIER");
        var day=form.day();
        if(day.isAfter(LocalDate.now()) || (!shift&&!YearMonth.from(day).isBefore(YearMonth.now())))
            throw new BizException(BIZ_RULE_INVALID,"只可交接当日或往日班次，月结限已结束的月份");
        String period=shift?day.toString():YearMonth.from(day).toString();
        String kind=shift?"SHIFT":"MONTH";
        long owner=shift?getCurrentEmpId():0;
        db.update("INSERT INTO bill_guard VALUES(?,?) ON DUPLICATE KEY UPDATE biz_id=biz_id",shift?10:11,shift?owner:day.withDayOfMonth(1).toEpochDay());
        if(db.queryForObject("SELECT COUNT(*) FROM closing WHERE period=? AND kind=? AND (?=0 OR emp_id=?)",Integer.class,
                period,kind,owner,owner)>0) throw new BizException(BIZ_STATUS_INVALID,"该期间已经结账");
        var target=expected(day);
        if (!shift && target.compareTo(form.actual())!=0) throw new BizException(BIZ_RULE_INVALID,"月结金额不符，请先对账");
        db.update("INSERT INTO closing(period,kind,emp_id,total,actual,note) VALUES(?,?,?,?,?,?)",
                period,kind,getCurrentEmpId(),target,form.actual(),form.note());
    }

    /**
     * 方法描述: 查询外部账单核对记录
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> differences(){
        return db.queryForList("""
            SELECT entry_id AS id,source,ref_no AS refNo,expected,reported,status,reason,
                   operator_id AS operatorId,updated_at AS updatedAt
            FROM reconciliation ORDER BY status='OPEN' DESC,entry_id DESC LIMIT 1000
            """);
    }

    /**
     * 方法描述: 比对导入流水并跟踪差异
     * @param input 账单明细
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    @Transactional(rollbackFor=Exception.class)
    public int reconcile(Import input){
        int count=0;
        Set<String> seen=new HashSet<>();
        for(Row row:input.rows()){
            if(!seen.add(row.refNo().toUpperCase(Locale.ROOT))) throw new BizException(PARAM_INVALID,"文件中有重复单号");
            var totals=db.queryForList("""
              SELECT (CASE ? WHEN 'INSURANCE' THEN insurance_amount+personal_account_amount
                WHEN 'PAYMENT' THEN self_pay_amount ELSE total_amount END)
              * IF(r.refund_no=?,-1,1) AS amount FROM payment_order p LEFT JOIN refund_record r USING(pay_id)
              WHERE p.pay_no=? OR r.refund_no=?
              """, BigDecimal.class,input.source(),row.refNo(),row.refNo(),row.refNo());
            BigDecimal expected=totals.isEmpty()?null:totals.get(0);
            boolean ok=expected!=null&&expected.compareTo(row.amount())==0;
            if(!ok) count++;
            db.update("""
              INSERT INTO reconciliation(source,ref_no,expected,reported,status,operator_id) VALUES(?,?,?,?,?,?)
              ON DUPLICATE KEY UPDATE status=IF(status='RESOLVED' AND expected<=>VALUES(expected) AND reported=VALUES(reported),status,VALUES(status)),
                reason=IF(status='RESOLVED',reason,NULL),operator_id=IF(status='RESOLVED',operator_id,VALUES(operator_id)),
                expected=VALUES(expected),reported=VALUES(reported)
              """,input.source(),row.refNo(),expected,row.amount(),ok?"MATCH":"OPEN",getCurrentEmpId());
        }
        return count;
    }
    /**
     * 方法描述: 记录差异处理说明
     * @param id 目标记录编号
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void resolve(long id,Resolution req){
        if(db.update("UPDATE reconciliation SET status='RESOLVED',reason=?,operator_id=? WHERE entry_id=? AND status='OPEN'",
            req.note(),getCurrentEmpId(),id)!=1) throw new BizException(BIZ_STATUS_INVALID);
    }
}
