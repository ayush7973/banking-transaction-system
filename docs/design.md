DESIGN NOTE-
1. Transaction Boundaries
I have used @Transactional for deposit, withdrawal, and transfer operations. It helps ensure that all database changes are completed together. If an operation fails, the changes are rolled back.

2. Locking Strategy
I have used pessimistic locking to prevent multiple transactions from updating the same account balance at the same time.
During a transfer,both accounts are locked in ascending order of their account IDs to reduce the chances of deadlocks.

3. Idempotency
Every transaction has a unique transaction ID. Before processing a transaction, the application checks whether the ID already exists. A unique constraint in the database also prevents duplicate transaction IDs.

4. Index Selection
I have added indexes to columns that are frequently used in searches and reports:
customer_id – to find customer accounts.
source_account_id – to search transactions by source account.
dest_account_id – to search transactions by destination account.
status – to filter transactions by status.
created_at and transaction_type – to generate transaction reports.
transaction_id – to search transactions by their unique ID.

I used EXPLAIN and EXPLAIN ANALYZE to check how MySQL executes the reporting queries.