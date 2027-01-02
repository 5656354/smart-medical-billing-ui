package cn.edu.hebeu.smbp.service.impl.m2;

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
public class CalendarService {
    private final JdbcTemplate db;
    /**
     * 方法描述: 按日期及当前身份查询排班
     * @param start 起始日期
     * @param end 截止日期
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: 查询或计算结果
     **/
    public List<Map<String,Object>> range(LocalDate start, LocalDate end) {
        if (end.isBefore(start) || end.isAfter(start.plusDays(30))) throw new BizException(PARAM_INVALID);
        Long doc=hasRole("DOCTOR")?getCurrentEmpId():null;
        return db.queryForList("""
          SELECT s.schedule_id AS scheduleId,s.doctor_id AS doctorId,e.full_name AS doctorName,
                 s.dept_id AS deptId,d.dept_name AS deptName,s.work_date AS workDate,s.time_slot AS timeSlot,
                 s.reg_fee AS regFee,s.total_slots AS totalSlots,s.remaining_slots AS remainingSlots,s.status
          FROM doctor_schedule s JOIN employee e ON s.doctor_id=e.emp_id JOIN department d ON d.dept_id=s.dept_id
          WHERE s.work_date BETWEEN ? AND ? AND (? IS NULL OR s.doctor_id=?)
          ORDER BY work_date,time_slot,doctor_id
          """,start,end,doc,doc);
    }
}
