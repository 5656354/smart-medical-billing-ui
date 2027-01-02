package cn.edu.hebeu.smbp.service.impl.m4;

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

@Service
@RequiredArgsConstructor
public class VisitHistoryService {
    private final JdbcTemplate db;

    /**
     * 方法描述: 读取有权查阅的病历及版本
     * 患者仅查本人，医生仅从自己的接诊记录进入，历史限定本人经手的病例。
     * @param id 目标记录编号
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public Map<String,Object> history(long id) {
        var patient=hasRole("PATIENT")?getCurrentPatientId():null;
        var doctor=hasRole("DOCTOR")?getCurrentEmpId():null;
        var ids=db.queryForList("""
           SELECT r.patient_id FROM registration r JOIN doctor_schedule s USING(schedule_id)
           JOIN medical_record m USING(reg_id) WHERE r.reg_id=? AND (r.patient_id=? OR s.doctor_id=?)
           """,Long.class,id,patient,doctor);
        if(ids.isEmpty()) throw new BizException(NOT_FOUND);
        var visits=db.queryForList("""
            SELECT r.reg_id AS regId,r.reg_no AS regNo,s.work_date AS visitDate,d.dept_name AS dept,
                   m.encounter_type AS kind,m.chief_complaint AS chief,m.present_history AS history,m.diagnosis,
                   m.treatment_plan AS plan,m.ward FROM registration r JOIN medical_record m USING(reg_id)
            JOIN doctor_schedule s USING(schedule_id) JOIN department d ON s.dept_id=d.dept_id
            WHERE r.patient_id=? AND (? IS NULL OR s.doctor_id=?) AND m.is_locked=1 ORDER BY r.reg_id DESC LIMIT 100
            """,ids.get(0),doctor,doctor);
        var revisions=doctor==null?List.of():db.queryForList("""
            SELECT v.revision_id AS id,v.saved_at AS savedAt,v.doctor_id AS doctorId,v.chief_complaint AS chief,
                   v.present_history AS history,v.diagnosis,v.treatment_plan AS plan,v.encounter_type AS kind,v.ward
            FROM record_revision v JOIN medical_record m USING(record_id) WHERE m.reg_id=? ORDER BY revision_id DESC
            """, id);
        return Map.of("visits",visits,"revisions",revisions);
    }
}
