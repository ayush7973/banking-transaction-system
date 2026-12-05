BANKING TRANSACTION SYSTEM

-It is a backend application developed using Java, Spring Boot and MySQL. It manages customers, bank accounts and financial transactions.
-It supports deposits, withdrawals and funds transfers while maintaining all records.
-It also maintains database consistency and duplicate transaction prevention.


FEATURES
1. Customer creation and management
2. Bank account creation and management
3. Deposit money 
4. Withdraw money
5. Transfer money from one account to another
6. Account balance
7. Transaction history
8. Duplicate transaction ID prevention
9. Database transaction management 
10. Pessimistic locking for concurrent account updates.
11. Structured logging.

TECHNOLOGY 
1. JAVA 21
2. SPRING BOOT
3. SPRING DATA JPA
4. SPRING WEB
5. SPRING BOOT TEST
6. JUNIT5
7. MOCKITO
8. MySQL
9. MAVEN
10. SLF4J

DATABASE DESIGN
1. CUSTOMER- For customer information.
2. ACCOUNT- Store account details and balances.
3. TRANSACTION- Store deposit, withdrawal and transfer transaction details.
4. TRANSACTION_AUDIT- Stores transaction processing audit information.
5. FAILED_TRANSACTION- Stores failed transaction information.

REST API Endpoints
------------------------Customer APIs-----------------------------------
ENDPOINT                                  DESCRIPTION
/api/customers                            Create a customer
/api/customers                             Retrieve customers

------------------------Account APIs------------------------------------
/api/accounts                             Create an account
/api/account(GET)                         Retrieve accounts

------------------------Transaction APIs--------------------------------
/api/transactions/deposit                 Deposit money
/api/transactions/withdraw                Withdraw money
/api/transactions/transfer                Transfer money


TRANSACTION SAFETY AND CONCURRENCY
- Used @Transactional annotation for database transaction
- Pessimistic locking is used while updating account balance to prevent multiple transaction from updating the balance at the same time.
- Duplicate transaction id are checked and protected by unique database constraint.

TESTING
- Unit test using JUnit5 and Mockito
- Deposit and withdrawal test
- Transfer test
- Insufficient balance check
- Duplicate transaction check
- Multithreaded performance testing

PERFORMANCE TESTING RESULT
-It is tested with 50000 transactions using different number of threads and transaction amount is Rs.1

Threads         Transactions          Successful        Failed       Execution time        Throughput
1                50000                  50000            0              333.09 s            150.11 TPS
5                50000                  50000            0              78.22 s             639.24 TPS
10               50000                  50000            0               49.93 s            1001.28 TPS
20               50000                  50000            0              160.50 s            311.52 TPS

Observation- Increasing the number of threads has reduced the throughput which indicates that excessive concurrency can introduce performance overhead.
           - 10 threads has provided the best throughput 
           -Using 20 threads reduced performance due to database contention, thread scheduling overhead.

SQL REPORTING
1. Top 10 accounts by transaction volume
2. Failed transactions grouped by reason
3. Daily transaction amount by type
4. Accounts having more than a specified number of transactions
5. Complete customer transaction history

Used EXPLAIN and EXPLAIN ANALYZE to examine the query execution, index usage and other operations.


ER DIAGRAM

erDiagram
CUSTOMER ||--o{ ACCOUNT : owns
TRANSACTION ||--o{ TRANSACTION_AUDIT : has
TRANSACTION ||--o{ FAILED_TRANSACTION : records

    CUSTOMER {
        VARCHAR customer_id PK
        VARCHAR full_name
        VARCHAR email
    }

    ACCOUNT {
        VARCHAR account_id PK
        VARCHAR customer_id FK
        DECIMAL balance
        VARCHAR status
    }

    TRANSACTION {
        BIGINT id PK
        VARCHAR transaction_id UK
        VARCHAR transaction_type
        DECIMAL amount
        VARCHAR source_account_id
        VARCHAR dest_account_id
        VARCHAR status
    }

    TRANSACTION_AUDIT {
        BIGINT id PK
        VARCHAR transaction_id FK
        VARCHAR operation
        VARCHAR result
    }

    FAILED_TRANSACTION {
        BIGINT id PK
        VARCHAR transaction_id FK
        VARCHAR error_category
        VARCHAR error_message
    }


SYSTEM ARCHITECTURE DIAGRAM

                                    Client  
                                      |
                             Spring Boot REST API
                                      |
                                      |
       Customer Controller    Account Controller     Transaction Controller
                                      |
                                 Service Layer
                                      |
                            __________  ____________
                            |                      |
                  Transaction Management       Repository Layer
                            |                      |
             _____________________                 ________________
             |                   |                                |
     Pessimistic Locking  Multithreading-ExecutorService      MySQL Database
                                                                  |
                                         _____________________________________________________                
                                         |        |         |              |                 |
                                     Customer   Account  Transaction  Transaction Audit   Failed Transaction

SQL REPORTING QUERIES

1. Top 10 accounts by transaction volume

SELECT account_id, COUNT(*) AS total_transactions
FROM ( SELECT source_account_id AS account_id
FROM `transaction`WHERE source_account_id IS NOT NULL
UNION ALL SELECT dest_account_id AS account_id FROM 
`transaction` WHERE dest_account_id IS NOT NULL) AS account_transactions GROUP BY account_id
ORDER BY total_transactions DESC LIMIT 10;

2. Failed transaction grouped by reason

SELECT account_id, COUNT(*) AS total_transactions FROM (
   SELECT source_account_id AS account_id FROM `transaction`
   WHERE source_account_id IS NOT NULL
   UNION ALL SELECT dest_account_id AS account_id
   FROM `transaction` WHERE dest_account_id IS NOT NULL) AS account_transactions
   GROUP BY account_id ORDER BY total_transactions DESC LIMIT 10;

3. Daily transaction amount by type

SELECT DATE(created_at) AS transaction_date,
transaction_type, SUM(amount) AS total_amount FROM `transaction`
GROUP BY DATE(created_at), transaction_type ORDER BY transaction_date DESC;

4. Accounts with more than N transactions

SELECT account_id, COUNT(*) AS total_transactions
   FROM ( SELECT source_account_id AS account_id FROM `transaction`
   WHERE source_account_id IS NOT NULL UNION ALL
   SELECT dest_account_id AS account_id FROM `transaction`
   WHERE dest_account_id IS NOT NULL) AS account_transactions
   GROUP BY account_id HAVING COUNT(*) > 5;

5. Complete customer transaction
   SELECT c.customer_id, c.full_name, a.account_id, t.transaction_id, t.transaction_type, t.amount,
   t.status, t.created_at FROM customer c JOIN account a
   ON c.customer_id = a.customer_id JOIN `transaction` t
   ON t.source_account_id = a.account_id OR t.dest_account_id = a.account_id
   ORDER BY c.customer_id, t.created_at DESC;