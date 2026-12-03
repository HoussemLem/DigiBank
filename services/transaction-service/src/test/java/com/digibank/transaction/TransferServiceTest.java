package com.digibank.transaction;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.digibank.transaction.dto.TransferRequest;
import com.digibank.transaction.dto.TransferResponse;
import com.digibank.transaction.domain.enums.TransferStatus;
import com.digibank.transaction.domain.enums.TransferType;
import com.digibank.transaction.exception.BusinessException;
import com.digibank.transaction.service.ITransferService;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class TransferServiceTest {

    @Autowired
    ITransferService service;

    private TransferRequest req(long src, long tgt, String amount) {
        return new TransferRequest(src, tgt, "client-test", new BigDecimal(amount), "TND", "test", TransferType.EXTERNAL_TRANSFER);
    }

    @Test
    void fullHappyPath_pending_validated_completed() {
        TransferResponse t = service.create(req(10, 11, "100"));
        assertThat(t.status()).isEqualTo(TransferStatus.PENDING);
        assertThat(t.reference()).startsWith("TRF-");

        assertThat(service.validate(t.id()).status()).isEqualTo(TransferStatus.VALIDATED);
        TransferResponse done = service.execute(t.id());
        assertThat(done.status()).isEqualTo(TransferStatus.COMPLETED);
        assertThat(done.completedAt()).isNotNull();

        assertThat(service.getValidations(t.id())).hasSize(4).allMatch(v -> v.passed());
        assertThat(service.getHistory(t.id())).hasSize(3);
    }

    @Test
    void blockedAccount_isRejected() {
        TransferResponse t = service.create(req(10, 99, "100"));
        assertThat(service.validate(t.id()).status()).isEqualTo(TransferStatus.REJECTED);
    }

    @Test
    void sameAccount_isRejected() {
        TransferResponse t = service.create(req(12, 12, "100"));
        assertThat(service.validate(t.id()).status()).isEqualTo(TransferStatus.REJECTED);
    }

    @Test
    void dailyLimit_isEnforced() {
        TransferResponse t1 = service.create(req(20, 21, "4000"));
        service.validate(t1.id());
        service.execute(t1.id());
        TransferResponse t2 = service.create(req(20, 22, "1500"));
        assertThat(service.validate(t2.id()).status()).isEqualTo(TransferStatus.REJECTED);
    }

    @Test
    void completedTransfer_cannotBeUpdatedOrDeleted() {
        TransferResponse t = service.create(req(30, 31, "10"));
        service.validate(t.id());
        service.execute(t.id());
        assertThatThrownBy(() -> service.update(t.id(), req(30, 31, "20"))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.delete(t.id())).isInstanceOf(BusinessException.class);
    }
}
