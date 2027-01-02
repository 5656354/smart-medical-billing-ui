package cn.edu.hebeu.smbp.service.impl.m7;

import cn.edu.hebeu.smbp.common.exception.BizException;
import cn.edu.hebeu.smbp.service.impl.m6.TenderService;
import cn.edu.hebeu.smbp.service.impl.m6.TenderService.Leg;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.assertj.core.api.Assertions.*;

class WorkflowRulesTest {
    @Test
    void exactCentsAndPatientRestrictions() {
        Leg card = new Leg(1, new BigDecimal("0.10"));
        Leg cash = new Leg(2, new BigDecimal("0.20"));
        assertThat(TenderService.sum(List.of(card,cash),false)).isEqualByComparingTo("0.30");
        assertThatThrownBy(() -> TenderService.sum(List.of(card,cash),true)).isInstanceOf(BizException.class);
        assertThatThrownBy(() -> TenderService.sum(List.of(card,card),false)).isInstanceOf(BizException.class);
        assertThatThrownBy(() -> TenderService.sum(List.of(new Leg(3,BigDecimal.ZERO)),false))
                .isInstanceOf(BizException.class);
    }

    @Test
    void estimateNeedsHistoryAndNeverInventsANegativeShortfall() {
        var empty = AnalyticsService.estimate(List.of(),BigDecimal.ZERO);
        assertThat(empty).doesNotContainKeys("method","predicted");
        var single = AnalyticsService.estimate(List.of(Map.of("pay_method",3,"self_pay_amount",20)),BigDecimal.TEN);
        assertThat(single).containsEntry("method",3).containsEntry("shortfall",new BigDecimal("10.00"));
        assertThat(AnalyticsService.estimate(List.of(Map.of("pay_method",0,"self_pay_amount",0)),BigDecimal.TEN))
                .containsEntry("shortfall",BigDecimal.ZERO);
    }

    @Test
    void threeNeighborsLearnAnAlternatingSequence() {
        Map<String,Object> a = Map.of("pay_method",1,"self_pay_amount",10);
        Map<String,Object> b = Map.of("pay_method",4,"self_pay_amount",30);
        var result = AnalyticsService.estimate(List.of(a,b,a,b,a,b,a),BigDecimal.ONE);
        assertThat(result).containsEntry("method",4).containsEntry("predicted",new BigDecimal("30.00"));
    }

    @Test
    void historicalOutliersNeedEnoughSamplesAndRemainRobustToSpike() {
        var history = new ArrayList<>(Collections.nCopies(19, BigDecimal.TEN));
        assertThat(InsuranceAuditListener.unusuallyHigh(history, BigDecimal.valueOf(500))).isFalse();
        history.add(BigDecimal.valueOf(50000));
        assertThat(InsuranceAuditListener.unusuallyHigh(history, BigDecimal.valueOf(25))).isFalse();
        assertThat(InsuranceAuditListener.unusuallyHigh(history, BigDecimal.valueOf(500))).isTrue();
    }

    private FinanceService.Import parse(String text) {
        return ReconciliationFile.parse("HIS",new MockMultipartFile("file",text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void importUtf8AndRejectInvalidMoneyOrVolume() {
        var form = parse("\uFEFFP001, 18.5\r\nR2\t-18.50\n\nA，0");
        assertThat(form.rows()).hasSize(3);
        assertThat(form.rows().get(1).amount()).isEqualByComparingTo("-18.5");
        for (String input : List.of(" ", "A,1.230", "P,1e3", "=A1,1", "P1,1\n".repeat(501),"a".repeat(100001)))
            assertThatThrownBy(() -> parse(input)).isInstanceOf(BizException.class);
    }
}
