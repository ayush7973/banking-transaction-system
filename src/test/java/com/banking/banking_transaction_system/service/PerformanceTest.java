package com.banking.banking_transaction_system.service;

import com.banking.banking_transaction_system.entity.Account;
import com.banking.banking_transaction_system.entity.Customer;
import com.banking.banking_transaction_system.entity.Transaction;
import com.banking.banking_transaction_system.repository.AccountRepository;
import com.banking.banking_transaction_system.repository.CustomerRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureTestDatabase(replace=AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "logging.level.com.banking_transaction_system.service.TransactionService=WARN")
public class PerformanceTest {
    @Autowired
    private TransactionService transactionService;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private CustomerRepository customerRepository;

    private static final int total_transaction=50000;
    private static final int total_account=20;

    @Test
    void transactionPerformance() throws Exception{
        int [] threadCounts={1,5,10,15};
        for(int threadCount: threadCounts){
            System.out.println("Testing wiht "+threadCount+"threads" );
            String uniqueId= UUID.randomUUID().toString().substring(0,8);
            Customer customer= Customer.builder().customerId(uniqueId).fullName("Performance Test").email(uniqueId+"@example.com").phone("9876540321").build();
            customerRepository.save(customer);

            List<String> accountIds=new ArrayList<>();
            for(int i=1;i<=total_account;i++){
                String accountId="P"+uniqueId+i;
                Account account=Account.builder().accountId(accountId).customer(customer).accountType("SAVINGS").balance(BigDecimal.ZERO).status("ACTIVE").build();
                accountRepository.save(account);
                accountIds.add(accountId);
            }
            ExecutorService executor=Executors.newFixedThreadPool(threadCount);
            List<Future<Transaction>> futures= new ArrayList<>();
            long startTime=System.nanoTime();
            try {
                for (int i = 1; i <= total_transaction; i++) {
                    final int transactionNumber = i;
                    String transactionId = "P" + threadCount + uniqueId + i;
                    String accountId = accountIds.get((i - 1) % total_account);
                    Future<Transaction> future = executor.submit(() -> transactionService.deposit(transactionId, accountId, new BigDecimal("1.00")));
                    futures.add(future);
                }
                executor.shutdown();
                int successfulTransaction = 0;
                int failedTransaction = 0;
                for (Future<Transaction> future : futures) {
                    try {
                        future.get(5, TimeUnit.MINUTES);
                        successfulTransaction++;

                    } catch (ExecutionException e) {
                        failedTransaction++;
                        if (failedTransaction <= 5) {
                            System.out.println("Transaction failed-" + e.getCause().getMessage());
                        }
                    }
                }
                long endTime = System.nanoTime();
                double timeInSeconds = (endTime - startTime) / 1_000_000_000.0;
                double transactionsPerSecond = successfulTransaction / timeInSeconds;
                System.out.println("Total Transaction-" + total_transaction);
                System.out.println("Successful Transaction-" + successfulTransaction);
                System.out.println("Failed Transaction-" + failedTransaction);
                System.out.println("Execution time-" + timeInSeconds + "s");
                System.out.println("Transactions per second-" + transactionsPerSecond);
                assertEquals(total_transaction, successfulTransaction);
                assertEquals(0, failedTransaction);
            }
            finally {
                executor.shutdownNow();


            }
        }
    }
}
