package cn.edu.hebeu.smbp.service.impl.m6;

import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import cn.edu.hebeu.smbp.common.exception.BizException;
import cn.edu.hebeu.smbp.entity.PaymentOrder;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;

/** 分次实收台账。只在最后一次收齐时确认收入，原始业务单仍保持唯一。 */
@Service
@RequiredArgsConstructor
public class TenderBook {
    private final JdbcTemplate db;

    void lock(int type, Long id) {
        db.update("INSERT INTO bill_guard VALUES(?,?) ON DUPLICATE KEY UPDATE biz_id=biz_id",type,id);
    }

    BigDecimal collected(int type, Long id) {
        return db.queryForObject("SELECT COALESCE(SUM(amount),0) FROM tender WHERE biz_type=? AND biz_id=? AND status='OPEN'",
                BigDecimal.class,type,id);
    }

    void requireEmpty(int type, Long id) {
        lock(type,id);
        if (collected(type,id).signum() != 0)
            throw new BizException(BIZ_STATUS_INVALID,"存在预收款，请按剩余金额续缴或先退回预收款");
    }

    void complete(int type, Long id, Long payId) {
        db.update("UPDATE tender SET status='PAID',pay_id=? WHERE biz_type=? AND biz_id=? AND status='OPEN'",payId,type,id);
    }

    BigDecimal reverse(PaymentOrder order) {
        Long id = order.getPayId();
        var card = db.queryForObject("SELECT COALESCE(SUM(amount),0) FROM tender WHERE pay_id=? AND method=1 AND status='PAID'",BigDecimal.class,id);
        db.update("UPDATE tender SET status='REFUNDED' WHERE pay_id=? AND status='PAID'",id);
        return card;
    }
}
