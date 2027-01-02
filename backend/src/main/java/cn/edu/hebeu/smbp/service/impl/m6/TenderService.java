package cn.edu.hebeu.smbp.service.impl.m6;

import cn.edu.hebeu.smbp.common.exception.BizException;
import cn.edu.hebeu.smbp.dto.m6.BillingForm;
import cn.edu.hebeu.smbp.entity.PaymentOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;
import static cn.edu.hebeu.smbp.common.security.SecurityContextUtil.*;

@Service
@RequiredArgsConstructor
public class TenderService {
    private final PaymentService payments;
    private final TenderBook book;
    private final JdbcTemplate db;

    public record Leg(@NotNull @Min(1) @Max(5) Integer method, @NotNull @Positive @Digits(integer=8,fraction=2) BigDecimal amount) {}
    public record Submit(@Min(1) @Max(3) int bizType, @NotNull @Positive Long bizId, boolean forceSelfPay,
                         @NotBlank @Pattern(regexp="[a-zA-Z0-9_-]{12,60}") String requestId,
                         @NotEmpty @Size(max=5) List<@NotNull @Valid Leg> parts, @Positive Long cardId) {}
    public record Receipt(BigDecimal collected, BigDecimal remaining, PaymentOrder order) {}

    /**
     * 方法描述: 汇总合法且不重复的缴费渠道
     * @param parts 各渠道金额
     * @param patient 是否患者自助
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public static BigDecimal sum(List<Leg> parts, boolean patient) {
        Set<Integer> methods = new HashSet<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (Leg part : parts) {
            if (!methods.add(part.method()) || (patient && part.method()==2) || part.amount().signum()<=0)
                throw new BizException(PARAM_INVALID,"支付渠道不能重复，患者不能选择现金");
            sum = sum.add(part.amount());
        }
        return sum;
    }

    /**
     * 方法描述: 锁定业务单并收取预收款或结清尾款
     * 锁定业务单后复算，预收阶段不得扣医疗卡，也不能发药或接诊。
     * @param s 收款请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    @Transactional(rollbackFor = Exception.class)
    public Receipt collect(Submit s) {
        boolean patient = hasRole("PATIENT");
        var amount = sum(s.parts(),patient);
        book.lock(s.bizType(),s.bizId());
        if (db.queryForObject("SELECT COUNT(*) FROM tender WHERE request_id=?", Integer.class,s.requestId())>0)
            throw new BizException(DUPLICATE_CONFLICT,"预收已登记，请刷新查单");
        var bill = payments.preview(new BillingForm.Preview(s.bizType(),s.bizId(),s.forceSelfPay()));
        var prior = book.collected(s.bizType(),s.bizId());
        BigDecimal total = prior.add(amount);
        var rest = bill.selfPayAmount().subtract(total);
        if (rest.signum()<0) throw new BizException(BIZ_RULE_INVALID,"收款超过剩余自付金额，请刷新");
        BigDecimal card = BigDecimal.ZERO;
        for (Leg part : s.parts()) {
            if (part.method()==1) {
                if (s.cardId()==null || rest.signum()!=0)
                    throw new BizException(BIZ_RULE_INVALID,"医疗卡只支持结清尾款时使用");
                card=part.amount();
            }
            db.update("""
                INSERT INTO tender(biz_type,biz_id,patient_id,operator_id,method,amount,request_id,card_id)
                VALUES(?,?,?,?,?,?,?,?)
                """,s.bizType(),s.bizId(),bill.patientId(),patient?null:getCurrentEmpId(),
                    part.method(),part.amount(),s.requestId(),part.method()==1?s.cardId():null);
        }
        if (rest.signum()>0) return new Receipt(total,rest,null);
        int method = db.queryForObject("""
                SELECT IF(COUNT(DISTINCT method)>1,6,MIN(method)) FROM tender
                WHERE biz_type=? AND biz_id=? AND status='OPEN'
                """,Integer.class,s.bizType(),s.bizId());
        var order=payments.finish(new BillingForm.Settle(s.bizType(),s.bizId(),s.forceSelfPay(),method,s.cardId()),total,card);
        book.complete(s.bizType(),s.bizId(),order.getPayId());
        return new Receipt(total,rest,order);
    }

    // 仅查本地支付终态和未结预收，不创建支付单。患者身份取自登录上下文。
    /**
     * 方法描述: 核实本地入账及退费状态
     * @param type 业务类型
     * @param id 目标记录编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    @Transactional(readOnly=true)
    public Map<String,Object> status(int type,long id) {
        String column=switch(type) {
            case 1 -> "reg_id";
            case 2 -> "rx_id";
            case 3 -> "exam_id";
            default -> throw new BizException(PARAM_INVALID);
        };
        payments.checkOwner(type,id);
        var rows=db.queryForList("""
            SELECT pay_id AS payId,pay_no AS payNo,patient_id AS patientId,paid_at AS paidAt,
                total_amount AS totalAmount,insurance_amount AS insuranceAmount,
                personal_account_amount AS personalAccountAmount,self_pay_amount AS selfPayAmount,
                pay_method AS payMethod,status FROM payment_order WHERE
            """ +column+"=?",id);
        if(rows.isEmpty()) return Map.of("state","UNSETTLED","collected",book.collected(type,id));
        var order=rows.get(0);
        boolean paid=((Number)order.get("status")).intValue()==1;
        return Map.of("state",paid?"PAID":"REFUNDED","order",order,
                "parts",list(((Number)order.get("payId")).longValue()));
    }

    /**
     * 方法描述: 按权限查看预收记录或缴费拆分
     * @param payId 缴费单编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> list(Long payId) {
        Long patient = hasRole("PATIENT") ? getCurrentPatientId():null;
        return db.queryForList("""
                SELECT id,biz_type AS bizType,biz_id AS bizId,patient_id AS patientId,operator_id AS operatorId,
                       method,amount,created_at AS createdAt,status FROM tender
                WHERE ((? IS NULL AND status='OPEN') OR pay_id=?) AND (? IS NULL OR patient_id=?)
                ORDER BY id DESC
                """,payId,payId,patient,patient);
    }

    /**
     * 方法描述: 核销尚未结算的预收款
     * @param id 目标记录编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor = Exception.class)
    public void cancel(long id) {
        var rows=db.queryForList("SELECT biz_type,biz_id FROM tender WHERE id=?",id);
        if(rows.isEmpty()) throw new BizException(NOT_FOUND);
        var row=rows.get(0);
        book.lock(((Number)row.get("biz_type")).intValue(),((Number)row.get("biz_id")).longValue());
        if(db.update("UPDATE tender SET status='VOID' WHERE id=? AND status='OPEN'",id)!=1)
            throw new BizException(BIZ_STATUS_INVALID);
    }
}
