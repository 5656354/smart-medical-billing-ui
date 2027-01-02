package cn.edu.hebeu.smbp.service.impl.m7;

import cn.edu.hebeu.smbp.common.exception.BizException;
import static cn.edu.hebeu.smbp.common.security.SecurityContextUtil.*;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;
import java.math.*;
import java.time.*;
import java.util.*;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** 已缴订单用于个人预测。运营统计按实际事件日期计算，退费单列。 */
@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final JdbcTemplate db;

    /**
     * 方法描述: 统计收入和挂号趋势及库存消耗
     * @param start 起始日期
     * @param end 截止日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public Map<String,Object> summary(LocalDate start, LocalDate end){
        if(end.isBefore(start) || end.isAfter(start.plusDays(365))) throw new BizException(PARAM_INVALID,"统计区间最多 366 天");
        var until=end.plusDays(1);
        var days=db.queryForList("""
          SELECT dt, SUM(net) AS income,SUM(n) AS registrations,SUM(covered) AS covered,SUM(gross) AS gross FROM (
           SELECT DATE(paid_at) dt,total_amount net,0 n,insurance_amount+personal_account_amount covered,total_amount gross
           FROM payment_order WHERE paid_at>=? AND paid_at<?
           UNION ALL SELECT DATE(refunded_at),-refund_amount,0,0,0 FROM refund_record WHERE refunded_at>=? AND refunded_at<?
           UNION ALL SELECT DATE(created_at),0,1,0,0 FROM registration WHERE created_at>=? AND created_at<?
          ) flows GROUP BY dt ORDER BY dt
          """,start,until,start,until,start,until);
        var drugs=db.queryForList("""
          SELECT m.drug_name AS name,m.unit, COALESCE(x.used,0) AS consumed,
          m.stock_qty-COALESCE(x.since_start,0) AS opening,m.stock_qty-COALESCE(x.since_end,0) AS ending
          FROM medicine m LEFT JOIN
            (SELECT drug_id, SUM(IF(created_at<? AND change_type IN (2,3),-change_qty,0)) AS used,
              SUM(change_qty) AS since_start, SUM(IF(created_at>=?,change_qty,0)) AS since_end
             FROM medicine_stock_log WHERE created_at>=? GROUP BY drug_id) x ON x.drug_id=m.drug_id
          ORDER BY consumed DESC,m.drug_id
          """,until,until,start);
        var items=db.queryForList("""
          SELECT i.category,COUNT(*) AS qty,SUM(p.total_amount) AS amount FROM payment_order p
          JOIN exam_order e USING(exam_id) JOIN medical_item i USING(item_id)
          WHERE p.paid_at>=? AND p.paid_at<? GROUP BY i.category ORDER BY i.category
          """,start,until);
        // 先按收款日和退费日拆开事件，再按实际支付组成展开。医保分摊每单只计一次。
        var channels=db.queryForList("""
          WITH flow AS (
            SELECT pay_id,0 AS reversed FROM payment_order WHERE paid_at>=? AND paid_at<?
            UNION ALL SELECT pay_id,1 FROM refund_record WHERE refunded_at>=? AND refunded_at<?
          ), parts AS (
            SELECT COALESCE(t.method,p.pay_method) AS method, f.reversed, COALESCE(t.amount,p.self_pay_amount) AS amount
              FROM flow f JOIN payment_order p USING(pay_id) LEFT JOIN tender t ON t.pay_id=p.pay_id
              WHERE p.self_pay_amount>0
            UNION ALL SELECT 7,f.reversed,p.insurance_amount FROM flow f JOIN payment_order p USING(pay_id)
              WHERE p.insurance_amount>0
            UNION ALL SELECT 8,f.reversed,p.personal_account_amount FROM flow f JOIN payment_order p USING(pay_id)
              WHERE p.personal_account_amount>0
          )
          SELECT method,SUM(IF(reversed=0,amount,0)) AS gross,SUM(IF(reversed=1,amount,0)) AS refunds,
            SUM(IF(reversed=1,-amount,amount)) AS net FROM parts GROUP BY method ORDER BY method
          """,start,until,start,until);
        return Map.of("days",days,"drugs",drugs,"items",items,"channels",channels);
    }

    /**
     * 方法描述: 按本人历史样本估计下次自付与偏好渠道
     * 以本人最近已支付单据做加权近邻回归，金额越接近当前预测，渠道投票权重越大。
     * @param orders 按时间倒序的本人订单
     * @param balance 可用卡余额
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public static Map<String,Object> estimate(List<Map<String,Object>> orders,BigDecimal balance){
        Map<String,Object> answer=new LinkedHashMap<>();
        answer.put("samples",orders.size());
        answer.put("balance",balance);
        if(orders.isEmpty()) return answer;
        double sum=0,weights=0;
        for(int i=0;i<orders.size();i++){
            double w=Math.pow(.92,i);
            sum+=((Number)orders.get(i).get("self_pay_amount")).doubleValue()*w;
            weights+=w;
        }
        double target=sum/weights;
        // 倒序序列中用历史第 i 笔预测它的下一笔 i-1，避免把当前样本放入训练标签。
        if (orders.size() >= 6) {
            record Neighbor(double distance, double next, int age) {}
            List<Neighbor> neighbors = new ArrayList<>();
            double last = ((Number)orders.get(0).get("self_pay_amount")).doubleValue();
            for (int i = 1; i < orders.size(); i++) {
                double v = ((Number)orders.get(i).get("self_pay_amount")).doubleValue();
                double next = ((Number)orders.get(i-1).get("self_pay_amount")).doubleValue();
                neighbors.add(new Neighbor(Math.abs(v-last), next, i));
            }
            neighbors.sort(Comparator.comparingDouble(Neighbor::distance));
            sum = weights = 0;
            for (Neighbor neighbor : neighbors.subList(0, 3)) {
                double w = Math.pow(.92, neighbor.age()) / (1+neighbor.distance());
                sum += neighbor.next() * w;
                weights += w;
            }
            target = sum / weights;
        }
        double[] votes=new double[7];
        for(int i=0;i<orders.size();i++){
            var row=orders.get(i);
            var v=((Number)row.get("self_pay_amount")).doubleValue();
            int method=((Number)row.get("pay_method")).intValue();
            if (method == 0) continue;
            votes[method]+=Math.pow(.92,i)/(1+Math.abs(v-target));
        }
        int best=0;
        for(int k=1;k<votes.length;k++) if(votes[k]>votes[best])best=k;
        var predicted=BigDecimal.valueOf(target).setScale(2,RoundingMode.HALF_UP);
        answer.put("predicted",predicted);
        answer.put("method",best);
        answer.put("shortfall",predicted.subtract(balance).max(BigDecimal.ZERO));
        return answer;
    }
    /**
     * 方法描述: 获取本人的费用及渠道估计
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public Map<String,Object> advice(){
        Long id=getCurrentPatientId();
        var orders=db.queryForList("""
          SELECT self_pay_amount,pay_method FROM payment_order WHERE patient_id=? AND status=1
          ORDER BY paid_at DESC,pay_id DESC LIMIT 30
          """,id);
        var balance=db.queryForObject("SELECT COALESCE(MAX(balance),0) FROM medical_card WHERE patient_id=? AND status=1",BigDecimal.class,id);
        return estimate(orders,balance);
    }
    /**
     * 方法描述: 查询医保分摊和退费流水
     * @param start 起始日期
     * @param end 截止日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> insurance(LocalDate start, LocalDate end){
        if(end.isBefore(start)||end.isAfter(start.plusDays(89)))throw new BizException(PARAM_INVALID,"请选择 90 天内的日期范围");
        return db.queryForList("""
          SELECT p.pay_no AS payNo,p.paid_at AS paidAt,p.total_amount AS total,p.insurance_amount AS fund,
           p.personal_account_amount AS account,p.self_pay_amount AS personal,r.refund_no AS refundNo,r.refunded_at AS refundedAt
          FROM payment_order p LEFT JOIN refund_record r USING(pay_id)
          WHERE (p.insurance_amount+p.personal_account_amount)>0
           AND ((p.paid_at>=? AND p.paid_at<?) OR (r.refunded_at>=? AND r.refunded_at<?))
          ORDER BY p.pay_id DESC
          """,start,end.plusDays(1),start,end.plusDays(1));
    }
}
