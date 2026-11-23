# IKIMINA COOPERATIVE DATABASE DOCUMENTATION
## MySQL Architecture & Schema Specifications (`ikimina_cooperative_db`)

---

### Database Overview

| Parameter | Configuration |
|---|---|
| **Database Name** | `ikimina_cooperative_db` |
| **DBMS Engine** | MySQL 8.0 / MariaDB 10.4 (InnoDB) |
| **Default Port** | `3306` |
| **Character Set** | `utf8mb4` |
| **Collation** | `utf8mb4_unicode_ci` |
| **ACID Compliance** | Full transaction support (`START TRANSACTION`, `COMMIT`, `ROLLBACK`) |

---

### Entity Relationship Diagram (Mermaid)

```mermaid
erDiagram
    COOPERATIVES ||--o{ USERS : "employs/registers"
    ROLES ||--o{ USERS : "classifies"
    USERS ||--o| SAVINGS_ACCOUNTS : "owns"
    USERS ||--o{ LOANS : "applies_for"
    USERS ||--o{ WITHDRAWAL_REQUESTS : "requests"
    USERS ||--o{ TRANSACTIONS : "generates"
    COOPERATIVES ||--o{ TRANSACTIONS : "records"
    USERS ||--o{ NOTIFICATIONS : "receives"
    USERS ||--o{ AUDIT_LOGS : "triggers"
    PROVINCES ||--o{ DISTRICTS : "contains"
    DISTRICTS ||--o{ SECTORS : "contains"
    SECTORS ||--o{ CELLS : "contains"
    CELLS ||--o{ VILLAGES : "contains"

    COOPERATIVES {
        int id PK
        string code UK
        string name
        string registration_number UK
        string category
        string province
        string district
        string sector
        string phone
        string email
        string status
        timestamp created_at
    }

    USERS {
        int id PK
        int role_id FK
        int cooperative_id FK
        string member_number UK
        string full_name
        string email UK
        string phone UK
        string national_id UK
        string password_hash
        string status
        timestamp created_at
    }

    SAVINGS_ACCOUNTS {
        int id PK
        int cooperative_id FK
        int user_id FK
        decimal confirmed_balance
        decimal share_balance
        int shares_count
        string status
        timestamp updated_at
    }

    LOANS {
        int id PK
        string loan_reference UK
        int cooperative_id FK
        int user_id FK
        decimal principal_amount
        decimal interest_rate
        int term_months
        decimal interest_amount
        decimal total_payable
        decimal amount_repaid
        decimal outstanding_balance
        decimal monthly_installment
        string purpose
        string status
        string disbursement_reference
        timestamp disbursement_date
        string president_comment
        timestamp created_at
    }

    WITHDRAWAL_REQUESTS {
        int id PK
        string request_reference UK
        int cooperative_id FK
        int user_id FK
        decimal requested_amount
        string reason
        string destination_account
        boolean is_emergency
        string status
        string decision_comment
        timestamp created_at
    }

    TRANSACTIONS {
        int id PK
        string transaction_reference UK
        int cooperative_id FK
        int user_id FK
        string type
        decimal amount
        string payment_method
        string status
        string description
        timestamp created_at
    }

    AUDIT_LOGS {
        int id PK
        string event
        int user_id FK
        string acting_user
        string role
        int cooperative_id FK
        string ip_address
        string details
        string result
        timestamp created_at
    }
```

---

### Detailed Table Definitions

#### 1. `roles`
Stores application authorization roles.
- `id` (INT, PK, AUTO_INCREMENT)
- `name` (VARCHAR(30), UNIQUE): `ADMIN`, `PRESIDENT`, `MEMBER`.
- `description` (VARCHAR(150))

#### 2. `cooperatives`
Stores autonomous cooperatives operating under the platform.
- `id` (INT, PK, AUTO_INCREMENT)
- `code` (VARCHAR(20), UNIQUE): e.g. `COOP-001`.
- `name` (VARCHAR(150)): Legal cooperative name.
- `registration_number` (VARCHAR(100), UNIQUE): RCA registration number.
- `category` (VARCHAR(50)): e.g. `Savings & Credit`.
- `province`, `district`, `sector`, `address` (VARCHAR(100))
- `phone` (VARCHAR(30)), `email` (VARCHAR(100))
- `status` (ENUM): `'ACTIVE'`, `'SUSPENDED'`, `'PENDING_REVIEW'`, `'ARCHIVED'`.
- `created_at` (TIMESTAMP)

#### 3. `users`
Central user registry across all cooperatives.
- `id` (INT, PK, AUTO_INCREMENT)
- `role_id` (INT, FK -> `roles.id`)
- `cooperative_id` (INT, NULLABLE, FK -> `cooperatives.id`)
- `member_number` (VARCHAR(50), UNIQUE, NULLABLE): e.g. `MEM-2024-0188`.
- `full_name` (VARCHAR(150))
- `email` (VARCHAR(150), UNIQUE)
- `phone` (VARCHAR(30), UNIQUE)
- `national_id` (VARCHAR(20), UNIQUE, NULLABLE): 16-digit Rwandan NID.
- `password_hash` (VARCHAR(255)): BCRYPT hash.
- `status` (ENUM): `'ACTIVE'`, `'SUSPENDED'`, `'PENDING'`.
- `created_at` (TIMESTAMP)

#### 4. `savings_accounts`
Tracks member liquid savings and share capital.
- `id` (INT, PK, AUTO_INCREMENT)
- `cooperative_id` (INT, FK -> `cooperatives.id`)
- `user_id` (INT, UNIQUE, FK -> `users.id`)
- `confirmed_balance` (DECIMAL(14,2)): Liquid funds available for withdrawal/collateral.
- `share_balance` (DECIMAL(14,2)): Statutory cooperative equity shares.
- `shares_count` (INT): Number of shares owned (10,000 RWF per share).
- `status` (ENUM): `'ACTIVE'`, `'DORMANT'`, `'FROZEN'`.
- `updated_at` (TIMESTAMP)

#### 5. `loans`
Manages loan lifecycle, amortization, and repayments.
- `id` (INT, PK, AUTO_INCREMENT)
- `loan_reference` (VARCHAR(50), UNIQUE): e.g. `LOAN-2024-001`.
- `cooperative_id` (INT, FK -> `cooperatives.id`)
- `user_id` (INT, FK -> `users.id`)
- `principal_amount` (DECIMAL(12,2))
- `interest_rate` (DECIMAL(5,2)): Fixed 9.00% annual prorated.
- `term_months` (INT): 3, 6, 9, or 12 months.
- `interest_amount` (DECIMAL(12,2)): `principal * 0.09 * (term_months / 12)`.
- `total_payable` (DECIMAL(12,2)): `principal + interest_amount`.
- `amount_repaid` (DECIMAL(12,2))
- `outstanding_balance` (DECIMAL(12,2))
- `monthly_installment` (DECIMAL(12,2))
- `purpose` (VARCHAR(255))
- `status` (ENUM): `'UNDER_REVIEW'`, `'ACTIVE'`, `'COMPLETED'`, `'REJECTED'`, `'DEFAULTED'`.
- `disbursement_reference` (VARCHAR(50), NULLABLE)
- `disbursement_date` (DATETIME, NULLABLE)
- `president_comment` (VARCHAR(255), NULLABLE)
- `created_at` (TIMESTAMP)

#### 6. `withdrawal_requests`
Separates withdrawal request submission from fund disbursement.
- `id` (INT, PK, AUTO_INCREMENT)
- `request_reference` (VARCHAR(50), UNIQUE): e.g. `WTH-2024-082`.
- `cooperative_id` (INT, FK -> `cooperatives.id`)
- `user_id` (INT, FK -> `users.id`)
- `requested_amount` (DECIMAL(12,2))
- `reason` (VARCHAR(255))
- `destination_account` (VARCHAR(50)): Mobile money or bank account number.
- `is_emergency` (TINYINT(1)): Priority flagging.
- `status` (ENUM): `'UNDER_REVIEW'`, `'AWAITING_PAYMENT'`, `'PAID'`, `'REJECTED'`.
- `decision_comment` (VARCHAR(255), NULLABLE)
- `created_at` (TIMESTAMP)

#### 7. `transactions`
Double-entry ledger of all financial movements.
- `id` (INT, PK, AUTO_INCREMENT)
- `transaction_reference` (VARCHAR(50), UNIQUE): e.g. `TXN-2024-89104`.
- `cooperative_id` (INT, FK -> `cooperatives.id`)
- `user_id` (INT, FK -> `users.id`)
- `type` (ENUM): `'CONTRIBUTION'`, `'WITHDRAWAL'`, `'LOAN_DISBURSEMENT'`, `'LOAN_REPAYMENT'`, `'SHARE_PURCHASE'`, `'FEE'`.
- `amount` (DECIMAL(12,2))
- `payment_method` (VARCHAR(50)): `MTN Mobile Money`, `Airtel Money`, `Bank Transfer`.
- `status` (ENUM): `'PENDING'`, `'COMPLETED'`, `'FAILED'`, `'REVERSED'`.
- `description` (VARCHAR(255))
- `created_at` (TIMESTAMP)

#### 8. `audit_logs`
Immutable compliance and security trail for every administrative and financial action.
- `id` (INT, PK, AUTO_INCREMENT)
- `event` (VARCHAR(100)): Action identifier (e.g. `LOAN_APPROVED`, `COOPERATIVE_CREATED`).
- `user_id` (INT, NULLABLE, FK -> `users.id`)
- `acting_user` (VARCHAR(150)): Name or role of the actor.
- `role` (VARCHAR(50)): `ADMIN`, `PRESIDENT`, `MEMBER`.
- `cooperative_id` (INT, NULLABLE, FK -> `cooperatives.id`)
- `ip_address` (VARCHAR(45)): Client IP.
- `details` (TEXT): Audit details description.
- `result` (VARCHAR(50)): `SUCCESS`, `FAILURE`.
- `created_at` (TIMESTAMP)

#### 9. Rwanda Administrative Locations (`provinces`, `districts`, `sectors`, `cells`, `villages`)
Cascading administrative hierarchy tables populated with official codes and active status for cooperative and member registration.

---

### Integrity & Foreign Key Constraints

1. `ON DELETE RESTRICT` on all financial tables (`loans`, `savings_accounts`, `transactions`) to prevent loss of audit history.
2. Unique constraints on all transaction and application references (`transaction_reference`, `loan_reference`, `request_reference`).
3. Decimal precision `DECIMAL(14,2)` prevents floating-point rounding errors in interest and balance calculations.
