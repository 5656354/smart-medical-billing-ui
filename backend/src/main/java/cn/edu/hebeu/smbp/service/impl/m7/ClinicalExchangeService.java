package cn.edu.hebeu.smbp.service.impl.m7;

import cn.edu.hebeu.smbp.common.exception.BizException;
import cn.edu.hebeu.smbp.dto.m4.ConsultForm.ExamResult;
import cn.edu.hebeu.smbp.service.impl.m3.PatientService;
import cn.edu.hebeu.smbp.service.impl.m4.ExamOrderService;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.*;
import static cn.edu.hebeu.smbp.common.security.SecurityContextUtil.getCurrentEmpId;

/** 本地接入端点。收费员只获得脱敏档案，经手医生需逐单确认检验或影像回传结果。 */
@Service
@RequiredArgsConstructor
public class ClinicalExchangeService {
    private final JdbcTemplate db;
    private final PatientService patients;
    private final ExamOrderService exams;
    private final ExchangeService events;

    public record Report(@NotNull @Pattern(regexp="LIS|PACS") String network,
                         @NotNull @Pattern(regexp="[a-zA-Z0-9_-]{1,64}") String externalId,
                         @NotNull @Pattern(regexp="[a-zA-Z0-9_-]{1,32}") String examNo,
                         @NotBlank @Size(max=16383) String resultContent) {}

    /**
     * 方法描述: 凭挂号单或卡号定位脱敏档案
     * @param refNo 本地凭证号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public Object lookup(String refNo) {
        var ids=db.queryForList("""
            SELECT patient_id FROM registration WHERE reg_no=?
            UNION SELECT patient_id FROM medical_card WHERE card_no=? AND status<>3
            """,Long.class,refNo,refNo);
        if (ids.size()!=1) throw new BizException(NOT_FOUND,"未找到对应挂号单或有效就诊卡");
        return patients.detail(ids.get(0));
    }

    /**
     * 方法描述: 核实归属并接收外部检查结果
     * @param report 检查报告
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void importReport(Report report) {
        var ids=db.queryForList("""
            SELECT e.exam_id FROM exam_order e JOIN medical_item i USING(item_id)
            JOIN medical_record m USING(record_id) JOIN registration r USING(reg_id)
            JOIN doctor_schedule s USING(schedule_id)
            WHERE e.exam_no=? AND i.category=? AND s.doctor_id=?
            """,Long.class,report.examNo(),report.network().equals("LIS")?2:1,getCurrentEmpId());
        if(ids.isEmpty()) throw new BizException(NOT_FOUND,"请核对本人经手的单号与检查类型");
        var id=ids.get(0);
        var prior=db.queryForList("""
            SELECT e.result_content FROM exchange_event x JOIN exam_order e ON e.exam_no=x.ref_no
            WHERE x.network=? AND x.external_id=? AND e.exam_id=? AND e.status=2
            """,String.class,report.network(),report.externalId(),id);
        if(!prior.isEmpty() && report.resultContent().equals(prior.get(0))) return;
        exams.submitExamResult(id,getCurrentEmpId(),new ExamResult(report.resultContent()));
        events.register(new ExchangeService.Event(report.network(),report.externalId(),report.examNo()));
    }
}
