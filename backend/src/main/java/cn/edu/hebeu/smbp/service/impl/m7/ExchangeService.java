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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import org.springframework.scheduling.annotation.Scheduled;

/** 本地联调网关，第三方流水只供核对，不能凭一条外部消息修改缴费状态。 */
@Service
@RequiredArgsConstructor
public class ExchangeService {
    private final JdbcTemplate db;
    public record Event(@NotNull @Pattern(regexp="HIS|LIS|PACS|INSURANCE|PAYMENT|SMS") String network,
                        @NotNull @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String externalId,
                        @NotNull @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String refNo){}
    public record Decision(@NotBlank @Size(max=220) String note){}

    /**
     * 方法描述: 查看最近的外部回执处理状态
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> list(){
        return db.queryForList("""
          SELECT event_id AS id,network,external_id AS externalId,ref_no AS refNo,state,message,attempts,
                 updated_at AS updatedAt,operator_id AS operatorId FROM exchange_event ORDER BY event_id DESC LIMIT 300
          """);
    }
    /**
     * 方法描述: 按平台及外部流水号登记回执
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void register(Event req){
        db.update("""
          INSERT INTO exchange_event(network,external_id,ref_no,state,operator_id) VALUES(?,?,?,'PENDING',?)
          ON DUPLICATE KEY UPDATE event_id=event_id
          """,req.network(),req.externalId(),req.refNo(),getCurrentEmpId());
        var saved=db.queryForMap("SELECT event_id,ref_no,state FROM exchange_event WHERE network=? AND external_id=? FOR UPDATE",
                req.network(),req.externalId());
        if (!req.refNo().equals(saved.get("ref_no"))) throw new BizException(DUPLICATE_CONFLICT,"外部流水号已关联其他单据");
        if("PENDING".equals(saved.get("state"))) check(((Number)saved.get("event_id")).longValue());
    }

    /**
     * 方法描述: 重新比对外部回执与本地单据
     * @param id 目标记录编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void check(long id){
        var data=db.queryForList("SELECT * FROM exchange_event WHERE event_id=? AND state IN ('PENDING','RETRY','MANUAL') FOR UPDATE",id);
        if(data.isEmpty())throw new BizException(BIZ_STATUS_INVALID);
        var r=data.get(0);
        var ref=r.get("ref_no");
        String sql=switch(r.get("network").toString()){
            case "HIS" -> "SELECT COUNT(*) FROM registration WHERE reg_no=?";
            case "LIS","PACS" -> "SELECT COUNT(*) FROM exam_order WHERE exam_no=? AND status=2";
            case "INSURANCE" -> "SELECT COUNT(*) FROM payment_order WHERE pay_no=? AND status=1 AND insurance_amount+personal_account_amount>0";
            case "PAYMENT" -> "SELECT COUNT(*) FROM payment_order WHERE pay_no=? AND status=1";
            default -> null;
        };
        boolean matched=sql!=null && db.queryForObject(sql,Integer.class,ref)>0;
        int attempts=((Number)r.get("attempts")).intValue()+1;
        String state=matched?"MATCH":(attempts>=3||sql==null?"MANUAL":"RETRY");
        String msg=matched?"本地记录一致，实际回执待渠道确认":sql==null?"短信平台未配置，未发送":"未找到相应有效记录，请核对单号和状态";
        db.update("UPDATE exchange_event SET state=?,message=?,attempts=? WHERE event_id=?",state,msg,attempts,id);
    }
    /**
     * 方法描述: 保存人工核对意见
     * @param id 目标记录编号
     * @param form 业务表单
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void decide(long id, Decision form){
        if(db.update("UPDATE exchange_event SET state='DONE',message=?,operator_id=? WHERE event_id=? AND state<>'DONE'",
                form.note(),getCurrentEmpId(),id)!=1)throw new BizException(BIZ_STATUS_INVALID);
    }
    /**
     * 方法描述: 分批重试待核对的回执
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Scheduled(fixedDelay=120000)
    @Transactional(rollbackFor=Exception.class)
    public void retry(){
        var ids=db.queryForList("""
            SELECT event_id FROM exchange_event WHERE state='RETRY' AND attempts<3
             AND updated_at<NOW()-INTERVAL 1 MINUTE ORDER BY event_id LIMIT 30 FOR UPDATE SKIP LOCKED
            """,Long.class);
        for(long id:ids)check(id);
    }
}
