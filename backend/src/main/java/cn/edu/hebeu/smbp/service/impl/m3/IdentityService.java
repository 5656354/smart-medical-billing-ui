package cn.edu.hebeu.smbp.service.impl.m3;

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

@Service
@RequiredArgsConstructor
public class IdentityService {
    private final JdbcTemplate db;
    public record Correction(@Pattern(regexp="[0-9]{17}[0-9Xx]") @NotBlank String idCard,
                             @NotBlank @Pattern(regexp="[0-9]{3}[0-9Xx]") String previousSuffix){}

    /**
     * 方法描述: 核对原证件后更正患者身份信息
     * @param id 目标记录编号
     * @param req 业务请求
     * @author: 刘斌
     * @date: 2026/12/31 15:55
     * @return: void
     **/
    @Transactional(rollbackFor=Exception.class)
    public void correct(long id, Correction req) {
        if(db.update("UPDATE patient SET id_card=? WHERE patient_id=? AND RIGHT(id_card,4)=?",
                req.idCard().toUpperCase(Locale.ROOT),id,req.previousSuffix())!=1)
            throw new BizException(BIZ_RULE_INVALID,"原证件末四位核验失败");
    }
}
