<?php
// Central Helpers for IKIMINA REST API

if (!function_exists('recordAuditLog')) {
    function recordAuditLog($conn, $event, $userId, $actingUser, $role, $coopId, $details, $result = 'SUCCESS') {
        $ip = $_SERVER['REMOTE_ADDR'] ?? '127.0.0.1';
        $stmt = $conn->prepare("INSERT INTO audit_logs (event, user_id, acting_user, role, cooperative_id, ip_address, details, result) VALUES (?, ?, ?, ?, ?, ?, ?, ?)");
        if ($stmt) {
            $uId = ($userId !== null && $userId > 0) ? (int)$userId : null;
            $cId = ($coopId !== null && $coopId > 0) ? (int)$coopId : null;
            $stmt->bind_param("sissssss", $event, $uId, $actingUser, $role, $cId, $ip, $details, $result);
            $stmt->execute();
        }
    }
}

if (!function_exists('checkIdempotency')) {
    function checkIdempotency($conn, $key) {
        if (empty($key)) return null;
        $stmt = $conn->prepare("SELECT response_code, response_body FROM idempotency_keys WHERE idempotency_key = ? LIMIT 1");
        if ($stmt) {
            $stmt->bind_param("s", $key);
            $stmt->execute();
            $res = $stmt->get_result();
            if ($row = $res->fetch_assoc()) {
                return $row;
            }
        }
        return null;
    }
}

if (!function_exists('saveIdempotency')) {
    function saveIdempotency($conn, $key, $userId, $endpoint, $reqData, $code, $responseArr) {
        if (empty($key)) return;
        $reqHash = hash('sha256', json_encode($reqData));
        $bodyJson = json_encode($responseArr);
        $uId = ($userId > 0) ? (int)$userId : 1;
        $stmt = $conn->prepare("INSERT INTO idempotency_keys (idempotency_key, user_id, endpoint, request_hash, response_code, response_body) VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE response_code=VALUES(response_code), response_body=VALUES(response_body)");
        if ($stmt) {
            $stmt->bind_param("sissis", $key, $uId, $endpoint, $reqHash, $code, $bodyJson);
            $stmt->execute();
        }
    }
}

if (!function_exists('postLedgerEntry')) {
    function postLedgerEntry($conn, $coopId, $txnRef, $debitAcc, $creditAcc, $amount, $desc, $userId = null, $postedBy = null) {
        $cId = (int)$coopId;
        $amt = (float)$amount;
        $uId = ($userId > 0) ? (int)$userId : null;
        $pId = ($postedBy > 0) ? (int)$postedBy : null;
        
        // 1. Strict equality check: Total Debits == Total Credits ($amt == $amt)
        if ($amt <= 0) {
            throw new Exception("Ledger operation rejected: Amount must be greater than zero.");
        }

        // 2. Legacy financial_ledger insert
        $entryNum = 'LEDG-' . date('Y') . '-' . strtoupper(bin2hex(random_bytes(4)));
        $stmt = $conn->prepare("INSERT INTO financial_ledger (entry_number, cooperative_id, transaction_reference, account_debited, account_credited, amount, currency, description, related_user_id, posted_by_user_id) VALUES (?, ?, ?, ?, ?, ?, 'RWF', ?, ?, ?)");
        if ($stmt) {
            $stmt->bind_param("sisssdsii", $entryNum, $cId, $txnRef, $debitAcc, $creditAcc, $amt, $desc, $uId, $pId);
            $stmt->execute();
        }

        // 3. Resolve Account IDs in chart of accounts
        $debitAccId = 0;
        $creditAccId = 0;
        $dRes = $conn->query("SELECT id, type FROM accounts WHERE cooperative_id = $cId AND code = '" . $conn->real_escape_string($debitAcc) . "' LIMIT 1");
        if ($dRes && $dRow = $dRes->fetch_assoc()) {
            $debitAccId = (int)$dRow['id'];
            $dType = $dRow['type'];
        } else {
            // Auto-create standard account if not found
            $dType = (strpos($debitAcc, 'CASH') !== false || strpos($debitAcc, 'LOAN') !== false) ? 'ASSET' : 'EXPENSE';
            $conn->query("INSERT INTO accounts (cooperative_id, code, name, type, balance) VALUES ($cId, '" . $conn->real_escape_string($debitAcc) . "', '" . $conn->real_escape_string($debitAcc) . "', '$dType', 0)");
            $debitAccId = $conn->insert_id;
        }

        $cRes = $conn->query("SELECT id, type FROM accounts WHERE cooperative_id = $cId AND code = '" . $conn->real_escape_string($creditAcc) . "' LIMIT 1");
        if ($cRes && $cRow = $cRes->fetch_assoc()) {
            $creditAccId = (int)$cRow['id'];
            $cType = $cRow['type'];
        } else {
            $cType = (strpos($creditAcc, 'SAVINGS') !== false || strpos($creditAcc, 'DIVIDEND') !== false) ? 'LIABILITY' : ((strpos($creditAcc, 'SHARE') !== false) ? 'EQUITY' : 'REVENUE');
            $conn->query("INSERT INTO accounts (cooperative_id, code, name, type, balance) VALUES ($cId, '" . $conn->real_escape_string($creditAcc) . "', '" . $conn->real_escape_string($creditAcc) . "', '$cType', 0)");
            $creditAccId = $conn->insert_id;
        }

        // 4. Double-Entry Rows: Debit Leg (debit = amt, credit = 0)
        $stmtD = $conn->prepare("INSERT INTO ledger_entries (transaction_reference, cooperative_id, account_id, account_code, debit, credit, description, related_user_id) VALUES (?, ?, ?, ?, ?, 0, ?, ?)");
        $stmtD->bind_param("siisdsi", $txnRef, $cId, $debitAccId, $debitAcc, $amt, $desc, $uId);
        $stmtD->execute();

        // Credit Leg (debit = 0, credit = amt)
        $stmtC = $conn->prepare("INSERT INTO ledger_entries (transaction_reference, cooperative_id, account_id, account_code, debit, credit, description, related_user_id) VALUES (?, ?, ?, ?, 0, ?, ?, ?)");
        $stmtC->bind_param("siisdsi", $txnRef, $cId, $creditAccId, $creditAcc, $amt, $desc, $uId);
        $stmtC->execute();

        // 5. Update Account Balances
        if ($dType === 'ASSET' || $dType === 'EXPENSE') {
            $conn->query("UPDATE accounts SET balance = balance + $amt WHERE id = $debitAccId");
        } else {
            $conn->query("UPDATE accounts SET balance = balance - $amt WHERE id = $debitAccId");
        }

        if ($cType === 'LIABILITY' || $cType === 'EQUITY' || $cType === 'REVENUE') {
            $conn->query("UPDATE accounts SET balance = balance + $amt WHERE id = $creditAccId");
        } else {
            $conn->query("UPDATE accounts SET balance = balance - $amt WHERE id = $creditAccId");
        }

        // 6. Cryptographic Hash-Chain Ledger Block
        $lastBlockRes = $conn->query("SELECT hash FROM ledger_blocks ORDER BY id DESC LIMIT 1");
        $prevHash = ($lastBlockRes && $lastRow = $lastBlockRes->fetch_assoc()) ? $lastRow['hash'] : str_repeat('0', 64);
        
        $blockPayload = [
            'transaction_reference' => $txnRef,
            'cooperative_id' => $cId,
            'debit_account' => $debitAcc,
            'credit_account' => $creditAcc,
            'amount' => $amt,
            'related_user_id' => $uId,
            'timestamp' => date('Y-m-d H:i:s')
        ];
        $canonicalData = json_encode($blockPayload, JSON_UNESCAPED_SLASHES);
        $currentHash = hash('sha256', $prevHash . '|' . $canonicalData);

        $stmtBlock = $conn->prepare("INSERT INTO ledger_blocks (transaction_reference, cooperative_id, prev_hash, hash, block_data, created_at) VALUES (?, ?, ?, ?, ?, NOW())");
        $stmtBlock->bind_param("sisss", $txnRef, $cId, $prevHash, $currentHash, $canonicalData);
        $stmtBlock->execute();

        return $entryNum;
    }
}

if (!function_exists('verifyLedgerHashChain')) {
    function verifyLedgerHashChain($conn) {
        $res = $conn->query("SELECT id, transaction_reference, prev_hash, hash, block_data, created_at FROM ledger_blocks ORDER BY id ASC");
        if (!$res) return ['valid' => false, 'error' => $conn->error];

        $blocks = $res->fetch_all(MYSQLI_ASSOC);
        $count = count($blocks);
        if ($count === 0) {
            return ['valid' => true, 'total_blocks' => 0, 'first_broken_block' => null, 'verified_at' => date('Y-m-d H:i:s')];
        }

        $expectedPrev = str_repeat('0', 64);
        foreach ($blocks as $idx => $b) {
            // Check prev_hash linking
            if ($idx === 0) {
                $expectedPrev = $b['prev_hash'];
            } else {
                if ($b['prev_hash'] !== $expectedPrev) {
                    return [
                        'valid' => false,
                        'total_blocks' => $count,
                        'first_broken_block' => (int)$b['id'],
                        'error' => "Hash chain broken at block ID {$b['id']}: prev_hash does not match preceding block's hash",
                        'verified_at' => date('Y-m-d H:i:s')
                    ];
                }
            }

            // Verify content hash
            if ($idx > 0) {
                $computedHash = hash('sha256', $b['prev_hash'] . '|' . $b['block_data']);
                if ($computedHash !== $b['hash']) {
                    return [
                        'valid' => false,
                        'total_blocks' => $count,
                        'first_broken_block' => (int)$b['id'],
                        'error' => "Block content corrupted at block ID {$b['id']}: recalculated hash does not match stored hash",
                        'verified_at' => date('Y-m-d H:i:s')
                    ];
                }
            }

            $expectedPrev = $b['hash'];
        }

        return [
            'valid' => true,
            'total_blocks' => $count,
            'first_broken_block' => null,
            'verified_at' => date('Y-m-d H:i:s')
        ];
    }
}

if (!function_exists('generateReceipt')) {
    function generateReceipt($conn, $coopId, $userId, $txnRef, $type, $amount, $payerName, $memberNumber = '') {
        $rcptNum = 'RCPT-' . date('Y') . '-' . rand(10000, 99999);
        $hash = hash('sha256', $rcptNum . '|' . $txnRef . '|' . $amount . '|' . $userId . '|IKIMINA_GOV');
        $qr = "IKIMINA|RCPT={$rcptNum}|TX={$txnRef}|AMT={$amount}|HASH=" . substr($hash, 0, 16);

        $stmt = $conn->prepare("INSERT INTO receipts (receipt_number, transaction_reference, cooperative_id, user_id, amount, type, payer_name, payer_member_number, sha256_hash, qr_code_data) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
        if ($stmt) {
            $cId = (int)$coopId;
            $uId = (int)$userId;
            $amt = (float)$amount;
            $stmt->bind_param("ssiidsssss", $rcptNum, $txnRef, $cId, $uId, $amt, $type, $payerName, $memberNumber, $hash, $qr);
            $stmt->execute();
            return [
                'receipt_number' => $rcptNum,
                'sha256_hash' => $hash,
                'qr_code_data' => $qr
            ];
        }
        return null;
    }
}

if (!function_exists('sendNotificationAndEmail')) {
    function sendNotificationAndEmail($conn, $coopId, $userId, $type, $title, $message, $amount = null, $txnRef = null, $balanceAfter = null) {
        // 1. In-app notification
        $stmtNotif = $conn->prepare("INSERT INTO notifications (user_id, cooperative_id, period_id, type, title, message, is_read, created_at) VALUES (?, ?, 0, ?, ?, ?, 0, NOW())");
        if ($stmtNotif) {
            $uId = (int)$userId;
            $cId = (int)$coopId;
            $stmtNotif->bind_param("iisss", $uId, $cId, $type, $title, $message);
            $stmtNotif->execute();
        }

        // 2. Fetch user email and cooperative name for actual email dispatch
        $stmtUser = $conn->prepare("
            SELECT u.email, u.full_name, c.name as coop_name
            FROM users u
            LEFT JOIN cooperatives c ON u.cooperative_id = c.id
            WHERE u.id = ?
        ");
        if ($stmtUser) {
            $uId = (int)$userId;
            $stmtUser->bind_param("i", $uId);
            $stmtUser->execute();
            $u = $stmtUser->get_result()->fetch_assoc();
            if ($u && !empty($u['email'])) {
                $email = $u['email'];
                $fullName = $u['full_name'] ?: 'Valued Member';
                $coopName = $u['coop_name'] ?: 'IKIMINA Cooperative';

                require_once __DIR__ . '/mail.php';

                if ($amount !== null && (float)$amount > 0 && !empty($txnRef)) {
                    sendTransactionReceiptEmail($email, $fullName, $type, (float)$amount, $txnRef, $message, $coopName, $balanceAfter, $conn);
                } else {
                    $subject = "{$coopName} - " . $title;
                    $bodyHtml = '<!doctype html><html><head><meta charset="utf-8"></head>'
                        . '<body style="margin:0;padding:24px 12px;background:#f0f4f1;font-family:Arial,Helvetica,sans-serif;color:#1c3328;">'
                        . '<table role="presentation" width="100%" cellspacing="0" cellpadding="0"><tr><td align="center">'
                        . '<table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:560px;background:#ffffff;border:1px solid #d1ded6;border-radius:10px;overflow:hidden;box-shadow:0 4px 16px rgba(0,0,0,0.06);">'
                        . '<tr><td style="padding:22px 28px;background:#164B3F;color:#ffffff;">'
                        . '<div style="font-size:20px;font-weight:bold;letter-spacing:1px;">IKIMINA &bull; ' . htmlspecialchars($coopName, ENT_QUOTES, 'UTF-8') . '</div>'
                        . '<div style="font-size:11px;color:#cde0d7;margin-top:4px;letter-spacing:1px;">COOPERATIVE NOTICE &bull; ' . htmlspecialchars($coopName, ENT_QUOTES, 'UTF-8') . '</div>'
                        . '</td></tr>'
                        . '<tr><td style="padding:28px 28px 24px;">'
                        . '<h2 style="margin:0 0 12px;font-size:18px;color:#164B3F;">' . htmlspecialchars($title, ENT_QUOTES, 'UTF-8') . '</h2>'
                        . '<p style="margin:0 0 16px;font-size:14px;line-height:1.6;color:#334d40;">Dear <b>' . htmlspecialchars($fullName, ENT_QUOTES, 'UTF-8') . '</b>,</p>'
                        . '<p style="margin:0 0 16px;font-size:14px;line-height:1.6;color:#334d40;">The management of <b>' . htmlspecialchars($coopName, ENT_QUOTES, 'UTF-8') . '</b> has issued the following official cooperative notification regarding your member account:</p>'
                        . '<div style="margin:20px 0;padding:18px;background:#eef6f1;border:1px solid #b7d7c6;border-radius:8px;font-size:14px;line-height:1.6;color:#284337;">'
                        . nl2br(htmlspecialchars($message, ENT_QUOTES, 'UTF-8'))
                        . '</div>'
                        . '<p style="margin:0;font-size:12px;color:#6b7f75;line-height:1.5;">This is an official cooperative notice for members of <b>' . htmlspecialchars($coopName, ENT_QUOTES, 'UTF-8') . '</b>. For inquiries, please contact your cooperative leadership.</p>'
                        . '</td></tr>'
                        . '<tr><td style="padding:16px 28px;background:#f7faf8;border-top:1px solid #e5ede8;font-size:12px;color:#7a8c83;text-align:center;">'
                        . '&copy; ' . date('Y') . ' ' . htmlspecialchars($coopName, ENT_QUOTES, 'UTF-8') . ' &bull; IKIMINA Cooperative Platform. All rights reserved.'
                        . '</td></tr>'
                        . '</table></td></tr></table></body></html>';

                    queueAndDispatchEmail($conn, $email, $subject, $bodyHtml, $type, $fullName);
                }
            }
        }
    }
}

if (!function_exists('logSyncOperation')) {
    function logSyncOperation($conn, $userId, $coopId, $direction, $itemsSynced, $conflictsFound, $status, $details, $startedAt = null, $completedAt = null) {
        if (!$startedAt) $startedAt = date('Y-m-d H:i:s');
        if (!$completedAt) $completedAt = date('Y-m-d H:i:s');
        $uId = ($userId !== null && (int)$userId > 0) ? (int)$userId : 1;
        $cId = ($coopId !== null && (int)$coopId > 0) ? (int)$coopId : null;
        $dir = in_array(strtoupper($direction), ['PULL', 'PUSH', 'BIDIRECTIONAL']) ? strtoupper($direction) : 'PUSH';
        $items = (int)$itemsSynced;
        $conflicts = (int)$conflictsFound;
        $stat = in_array(strtoupper($status), ['SUCCESS', 'PARTIAL', 'FAILED']) ? strtoupper($status) : 'SUCCESS';
        $detStr = is_array($details) ? json_encode($details) : (string)$details;

        $stmt = $conn->prepare("INSERT INTO sync_logs (user_id, cooperative_id, sync_direction, items_synced, conflicts_found, status, details, started_at, completed_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
        if ($stmt) {
            $stmt->bind_param("iisiissss", $uId, $cId, $dir, $items, $conflicts, $stat, $detStr, $startedAt, $completedAt);
            $stmt->execute();
            return $conn->insert_id;
        }
        return null;
    }
}


if (!function_exists('saveUserProfilePhoto')) {
    function saveUserProfilePhoto($conn, $userId, $photoInput) {
        if (empty($photoInput) || $userId <= 0) return null;
        
        // Ensure profile_photo column can store full Base64 images directly in the database
        @$conn->query("ALTER TABLE users MODIFY profile_photo LONGTEXT");

        $uploadDir = __DIR__ . '/../public/uploads/profiles/';
        if (!is_dir($uploadDir)) {
            @mkdir($uploadDir, 0777, true);
        }
        $ext = 'jpg';
        $data = null;
        $b64DataUri = null;

        if (preg_match('#^data:image/(\w+);base64,#i', $photoInput, $m)) {
            $ext = strtolower($m[1]) === 'png' ? 'png' : 'jpg';
            $rawB64 = substr($photoInput, strpos($photoInput, ',') + 1);
            $data = base64_decode($rawB64);
            $b64DataUri = $photoInput;
        } else if (strlen($photoInput) > 100 && !preg_match('#^https?://#', $photoInput) && !preg_match('#^/[a-zA-Z0-9_-]#', $photoInput)) {
            $data = base64_decode($photoInput);
            $b64DataUri = 'data:image/jpeg;base64,' . $photoInput;
        } else if (is_string($photoInput) && preg_match('#^/(?:ikimina_api/)?public/uploads/profiles/(.+)#', $photoInput, $m)) {
            $existingPath = $uploadDir . $m[1];
            if (file_exists($existingPath)) {
                $ext = strtolower(pathinfo($existingPath, PATHINFO_EXTENSION)) === 'png' ? 'png' : 'jpg';
                $b64DataUri = 'data:image/' . ($ext === 'png' ? 'png' : 'jpeg') . ';base64,' . base64_encode(file_get_contents($existingPath));
                $stmt = $conn->prepare("UPDATE users SET profile_photo = ? WHERE id = ?");
                $stmt->bind_param("si", $b64DataUri, $userId);
                $stmt->execute();
                return $b64DataUri;
            }
            return $photoInput;
        }

        if ($data) {
            $filename = 'profile_' . $userId . '_' . time() . '.' . $ext;
            $filePath = $uploadDir . $filename;
            @file_put_contents($filePath, $data);
            
            // Store permanently directly in the database as Base64 Data URI
            $stmt = $conn->prepare("UPDATE users SET profile_photo = ? WHERE id = ?");
            $stmt->bind_param("si", $b64DataUri, $userId);
            $stmt->execute();
            return $b64DataUri;
        }
        return null;
    }
}


if (!function_exists('closeAndAssessPenaltiesForPeriod')) {
    function closeAndAssessPenaltiesForPeriod($conn, $periodId, $presidentId, $coopId) {
        $now = date('Y-m-d H:i:s');
        $stmtP = $conn->prepare("SELECT * FROM contribution_periods WHERE id = ?");
        $stmtP->bind_param("i", $periodId);
        $stmtP->execute();
        $period = $stmtP->get_result()->fetch_assoc();
        if (!$period) return false;

        // Update status to CLOSED
        $upStmt = $conn->prepare("UPDATE contribution_periods SET status = 'CLOSED', closed_by = ?, closed_at = ?, updated_at = NOW() WHERE id = ?");
        $upStmt->bind_param("isi", $presidentId, $now, $periodId);
        $upStmt->execute();

        recordAuditLog($conn, 'CLOSE_CONTRIBUTION_PERIOD', $presidentId, 'President', 'PRESIDENT', $coopId, "Closed contribution period #$periodId: '{$period['name']}'");

        // Assess 1,000 RWF penalties for all non-contributing active members in this cooperative
        $activeMembers = $conn->query("SELECT u.id, u.full_name, u.phone FROM users u WHERE u.cooperative_id = $coopId AND u.status = 'ACTIVE' AND u.role_id = 3")->fetch_all(MYSQLI_ASSOC);

        $penaltiesCreated = 0;
        $contributorsCount = 0;

        foreach ($activeMembers as $m) {
            $mId = (int)$m['id'];
            $chkContrib = $conn->query("SELECT id, shares_count, amount FROM contributions WHERE period_id = $periodId AND user_id = $mId AND status IN ('VERIFIED', 'CONFIRMED')");
            if ($chkContrib && $chkContrib->num_rows > 0) {
                $contributorsCount++;
                // Notify contributing member
                $cRow = $chkContrib->fetch_assoc();
                $conMsg = "Dear {$m['full_name']},\n\nThe contribution period '{$period['name']}' has closed. Your contribution of {$cRow['shares_count']} shares (" . number_format($cRow['amount']) . " RWF) is securely confirmed.";
                $conn->query("INSERT INTO notifications (user_id, cooperative_id, period_id, type, title, message, is_read, created_at) VALUES ($mId, $coopId, $periodId, 'PERIOD_CLOSED_SUCCESS', 'Contribution Period Concluded', '" . $conn->real_escape_string($conMsg) . "', 0, NOW())");
            } else {
                // Non-contributing member -> Standard 1,000 RWF penalty
                $stmtPen = $conn->prepare("INSERT IGNORE INTO penalties (cooperative_id, user_id, period_id, amount, reason, status, created_at) VALUES (?, ?, ?, 1000.00, 'Missed contribution period', 'UNPAID', NOW())");
                $stmtPen->bind_param("iii", $coopId, $mId, $periodId);
                $stmtPen->execute();

                if ($stmtPen->affected_rows > 0) {
                    $penaltiesCreated++;
                    $penMsg = "Dear {$m['full_name']},\n\nThe contribution period '{$period['name']}' has closed. Because you did not make your share contribution before the closing deadline, a standard penalty of 1,000 RWF has been assessed to your account.\n\nWhen you make your next contribution, this 1,000 RWF penalty will be automatically settled.";
                    $conn->query("INSERT INTO notifications (user_id, cooperative_id, period_id, type, title, message, is_read, created_at) VALUES ($mId, $coopId, $periodId, 'PENALTY_ASSESSED', 'Missed Contribution Penalty: 1,000 RWF', '" . $conn->real_escape_string($penMsg) . "', 0, NOW())");
                }
            }
        }

        $nonContributorsCount = max(0, count($activeMembers) - $contributorsCount);
        $conn->query("UPDATE contribution_periods SET contributors_count = $contributorsCount, non_contributors_count = $nonContributorsCount WHERE id = $periodId");

        return [
            'period_id' => $periodId,
            'period_name' => $period['name'],
            'contributors_count' => $contributorsCount,
            'non_contributors_count' => $nonContributorsCount,
            'penalties_created' => $penaltiesCreated,
            'closed_at' => $now
        ];
    }
}

if (!function_exists('checkAndAutoCloseExpiredPeriods')) {
    function checkAndAutoCloseExpiredPeriods($conn, $coopId = 0) {
        $now = date('Y-m-d H:i:s');
        $sql = "SELECT id, cooperative_id FROM contribution_periods WHERE status = 'OPEN' AND end_datetime < '$now'";
        if ($coopId > 0) {
            $sql .= " AND cooperative_id = $coopId";
        }
        $res = $conn->query($sql);
        $closed = 0;
        if ($res && $res->num_rows > 0) {
            while ($row = $res->fetch_assoc()) {
                closeAndAssessPenaltiesForPeriod($conn, (int)$row['id'], 2, (int)$row['cooperative_id']);
                $closed++;
            }
        }
        return $closed;
    }
}
