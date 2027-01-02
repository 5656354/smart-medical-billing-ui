package cn.edu.hebeu.smbp.service.impl.m7;

import cn.edu.hebeu.smbp.common.exception.BizException;
import static cn.edu.hebeu.smbp.common.exception.ErrorCode.PARAM_INVALID;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.regex.Pattern;
import org.springframework.web.multipart.MultipartFile;

/** 平台约定的无表头两列文本，不解析公式、引号、嵌套分隔符，不在磁盘保留原始文件。 */
public final class ReconciliationFile {
    private static final Pattern ROW = Pattern.compile(
            "([A-Za-z0-9_-]{1,64})\\h*[,，\\t]\\h*(-?[0-9]{1,11}(?:\\.[0-9]{1,2})?)");

    private ReconciliationFile() {}

    public static FinanceService.Import parse(String source, MultipartFile file) {
        if (!java.util.Set.of("HIS","PAYMENT","INSURANCE").contains(source)
                || file.isEmpty() || file.getSize() > 100000)
            throw new BizException(PARAM_INVALID,"请确认来源并上传 100 KB 内的非空文本");
        String content;
        try {
            content = new String(file.getBytes(), StandardCharsets.UTF_8).replaceFirst("^\uFEFF", "");
        } catch (java.io.IOException ex) {
            throw new BizException(PARAM_INVALID, "文件无法读取");
        }
        var rows = new ArrayList<FinanceService.Row>();
        int index = 0;
        for (String line : content.split("\\R")) {
            index++;
            if (line.isBlank()) continue;
            var row = ROW.matcher(line.strip());
            if (!row.matches()) throw new BizException(PARAM_INVALID, "第 " + index + " 行格式有误");
            rows.add(new FinanceService.Row(row.group(1), new BigDecimal(row.group(2))));
        }
        if (rows.isEmpty() || rows.size()>500) throw new BizException(PARAM_INVALID,"每次核对 1 至 500 行");
        return new FinanceService.Import(source,rows);
    }
}
