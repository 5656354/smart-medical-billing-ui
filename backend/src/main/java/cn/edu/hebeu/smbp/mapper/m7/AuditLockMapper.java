package cn.edu.hebeu.smbp.mapper.m7;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AuditLockMapper {
    @Select("SELECT pay_id FROM payment_order WHERE pay_id = #{payId} FOR UPDATE")
    Long lockPayment(@Param("payId") Long payId);

    @Select("""
        SELECT p.total_amount FROM payment_order p
        JOIN payment_order current_order ON current_order.pay_id=#{payId}
        WHERE p.biz_type=current_order.biz_type AND p.status=1 AND p.pay_id < current_order.pay_id
          AND (p.insurance_amount+p.personal_account_amount)>0
        ORDER BY p.pay_id DESC LIMIT 200
        """)
    java.util.List<java.math.BigDecimal> history(@Param("payId") Long payId);
}
