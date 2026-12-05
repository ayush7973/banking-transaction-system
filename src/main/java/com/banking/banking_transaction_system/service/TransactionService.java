
package com.banking.banking_transaction_system.service;
import com.banking.banking_transaction_system.entity.Account;
import com.banking.banking_transaction_system.entity.Transaction;
import com.banking.banking_transaction_system.repository.AccountRepository;
import com.banking.banking_transaction_system.repository.TransactionRepository;
import com.banking.banking_transaction_system.entity.TransactionAudit;
import com.banking.banking_transaction_system.repository.TransactionAuditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.banking.banking_transaction_system.exception.InsufficientBalanceException;
import com.banking.banking_transaction_system.exception.AccountNotFoundException;
import com.banking.banking_transaction_system.exception.DuplicateTransactionException;
import com.banking.banking_transaction_system.exception.InvalidTransactionException;


import java.math.BigDecimal;
import java.time.LocalDateTime;
@Service
public class TransactionService{
    private static final Logger logger=LoggerFactory.getLogger(TransactionService.class);
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionAuditRepository transactionAuditRepository;
    private final FailureService failureAuditService;
     public TransactionService(AccountRepository accountRepository, TransactionRepository transactionRepository, TransactionAuditRepository transactionAuditRepository, FailureService failureAuditService){
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
         this.transactionAuditRepository = transactionAuditRepository;
         this.failureAuditService = failureAuditService;
     }
    @Transactional
    public Transaction deposit(String transactionId,String accountId,BigDecimal amount){
        long startTime=System.currentTimeMillis();
        logger.info("Deposit initiated |TransactionId:{}| AccountId:{}| Thread:{}",transactionId,accountId,Thread.currentThread().getName());
        try{
            validateTransactionId(transactionId);
            validateAmount(amount);
            Account account = accountRepository.findByAccountIdForUpdate(accountId).orElseThrow(()->new AccountNotFoundException("Account not exist"));
            validateAccount(account);
            account.setBalance(account.getBalance().add(amount));
            accountRepository.save(account);
            Transaction transaction=saveTransaction(transactionId,"DEPOSIT",amount,null,accountId);
            saveAudit(transactionId, "DEPOSIT", startTime);
            logger.info("Deposit done ,Transaction ID:{}, Account ID:{},Duration:{}ms",transactionId,accountId,System.currentTimeMillis()-startTime);
            return transaction;
        }
        catch(RuntimeException e){
            logger.warn("Deposit failed, Transaction ID:{} ,Account ID:{} ,Error Category:{} ,Reason:{},Duration:{}ms",
                    transactionId, accountId, e.getClass().getSimpleName(), e.getMessage(),
                    System.currentTimeMillis() - startTime);

            saveFailure(transactionId, e);
            throw e;
        }
    }
    @Transactional
    public Transaction withdraw(String transactionId,String accountId,BigDecimal amount){
        long startTime=System.currentTimeMillis();
        logger.info("Withdrawal initiated,TransactionId:{},AccountId:{},Thread:{}",transactionId,accountId,Thread.currentThread().getName());
        try{
            validateTransactionId(transactionId);
            validateAmount(amount);
            Account account = accountRepository.findByAccountIdForUpdate(accountId).orElseThrow(() -> new AccountNotFoundException("Account not exist"));
            validateAccount(account);
            if (account.getBalance().compareTo(amount) <0){
                throw new InsufficientBalanceException("Insufficient balance");
            }
            account.setBalance(account.getBalance().subtract(amount));
            accountRepository.save(account);
            Transaction transaction=saveTransaction(transactionId,"WITHDRAWAL",amount,accountId,null);
            saveAudit(transactionId, "WITHDRAWAL", startTime);
            logger.info("Withdrawal successful, TransactionId:{},AccountId:{}, Duration:{}ms",transactionId,accountId,System.currentTimeMillis()-startTime);
            return transaction;
        }
        catch(RuntimeException e){
            logger.warn("Withdrawal failed,TransactionId:{} ,AccountId:{},Error Category:{} ,Reason:{} ,Duration:{}ms",
                    transactionId, accountId, e.getClass().getSimpleName(), e.getMessage(),
                    System.currentTimeMillis() - startTime);

            saveFailure(transactionId, e);
            throw e;
        }
    }
    @Transactional
    public Transaction transfer(String transactionId, String sourceAccountId,String destAccountId,BigDecimal amount){
        long startTime = System.currentTimeMillis();
        logger.info("Transfer initiated,Transaction Id:{} ,Source Account:{} ,Destination Account:{} ,Thread:{}",transactionId,sourceAccountId,destAccountId,Thread.currentThread().getName());
        try{
            validateTransactionId(transactionId);
            validateAmount(amount);
            if (sourceAccountId.equals(destAccountId)) {
                throw new InvalidTransactionException("Source and destination is same");
            }
            String firstAccountId =sourceAccountId.compareTo(destAccountId)< 0?sourceAccountId:destAccountId;
            String secondAccountId =sourceAccountId.compareTo(destAccountId)< 0?destAccountId:sourceAccountId;
            Account firstAccount = accountRepository.findByAccountIdForUpdate(firstAccountId).orElseThrow(() -> new AccountNotFoundException("Account not exist"));
            Account secondAccount = accountRepository.findByAccountIdForUpdate(secondAccountId).orElseThrow(() -> new AccountNotFoundException("Account not exist"));
            Account sourceAccount =sourceAccountId.equals(firstAccountId)? firstAccount:secondAccount;
            Account destAccount =destAccountId.equals(firstAccountId)? firstAccount:secondAccount;
            validateAccount(sourceAccount);
            validateAccount(destAccount);
            if(sourceAccount.getBalance().compareTo(amount)<0){
                throw new InsufficientBalanceException("Insufficient balance");
            }
            sourceAccount.setBalance(sourceAccount.getBalance().subtract(amount));
            destAccount.setBalance(destAccount.getBalance().add(amount));
            accountRepository.save(sourceAccount);
            accountRepository.save(destAccount);
            Transaction transaction =saveTransaction(transactionId,"TRANSFER",amount, sourceAccountId,destAccountId);
            saveAudit(transactionId, "TRANSFER", startTime);
            logger.info("Transfer successful,TransactionId:{}, Source Account:{},Destination Account:{}, Duration:{}ms",transactionId,sourceAccountId,destAccountId,System.currentTimeMillis()-startTime);
            return transaction;
        }
        catch(RuntimeException e){
            logger.warn("Transfer failed,TransactionId:{} ,Source Account:{} ,Destination Account:{},Error Category:{},Reason:{},Duration:{}ms",
                    transactionId, sourceAccountId, destAccountId, e.getClass().getSimpleName(),
                    e.getMessage(), System.currentTimeMillis() - startTime);

            saveFailure(transactionId, e);
            throw e;
        }
    }
     private void validateAmount(BigDecimal amount){
        if (amount==null|| amount.compareTo(BigDecimal.ZERO)<= 0){
            throw new InvalidTransactionException("Amount not valid");
        }
    }
    private void validateAccount(Account account){
        if (!"ACTIVE".equals(account.getStatus())){
            throw new InvalidTransactionException("Account is not active");
        }
    }
    private void validateTransactionId(String transactionId){
        if (transactionRepository.existsByTransactionId(transactionId)){
            throw new DuplicateTransactionException("Duplicate transaction id");
        }
    }
    private Transaction saveTransaction(String transactionId,String type,BigDecimal amount,String sourceAccountId,String destAccountId){
        Transaction transaction=Transaction.builder().transactionId(transactionId).transactionType(type).amount(amount).sourceAccountId(sourceAccountId).destAccountId(destAccountId).status("SUCCESS").createdAt(LocalDateTime.now()).processedAt(LocalDateTime.now()).build();
        return transactionRepository.save(transaction);
    }
    private void saveAudit(String transactionId, String operation, long startTime) {

        TransactionAudit audit = TransactionAudit.builder().transactionId(transactionId).processedAt(LocalDateTime.now()).threadName(Thread.currentThread().getName()).durationMs(System.currentTimeMillis() - startTime).operation(operation).result("SUCCESS").build();
        transactionAuditRepository.save(audit);
    }
    private void saveFailure(String transactionId, RuntimeException e) {
        String errorCategory;
        if ("Insufficient balance".equals(e.getMessage())) {
            errorCategory = "INSUFFICIENT_BALANCE";
        } else if ("Account not exist".equals(e.getMessage())) {
            errorCategory = "ACCOUNT_NOT_FOUND";
        } else if ("Account is not active".equals(e.getMessage())) {
            errorCategory = "ACCOUNT_INACTIVE";
        } else if ("Duplicate transaction id".equals(e.getMessage())) {
            errorCategory = "DUPLICATE_TRANSACTION";
        } else if ("Amount not valid".equals(e.getMessage())) {
            errorCategory = "INVALID_AMOUNT";
        } else if ("Source and destination is same".equals(e.getMessage())) {
            errorCategory = "INVALID_TRANSACTION";
        } else {
            errorCategory = "SYSTEM_ERROR";
        }
        try {
            failureAuditService.saveFailure(transactionId, errorCategory, e.getMessage());
        }
        catch (RuntimeException failureException) {
            logger.error("Could not save failed transaction record for Transaction ID:{}",
                    transactionId, failureException);
        }
    }
    public java.util.List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }
}
