
package com.banking.banking_transaction_system.service;

import com.banking.banking_transaction_system.entity.FailedTransaction;
import com.banking.banking_transaction_system.repository.FailedTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class FailureService {
    private final FailedTransactionRepository failedTransactionRepository;
    public FailureService(FailedTransactionRepository failedTransactionRepository) {
        this.failedTransactionRepository = failedTransactionRepository;
    }
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveFailure(String transactionId, String errorCategory, String errorMessage) {
        FailedTransaction failedTransaction = FailedTransaction.builder().transactionId(transactionId).errorCategory(errorCategory).errorMessage(errorMessage == null ? "Unexpected error" :
                errorMessage.length() > 500 ? errorMessage.substring(0, 500) : errorMessage).failedAt(LocalDateTime.now()).build();
        failedTransactionRepository.save(failedTransaction);
    }
}
