<?php
// IKIMINA Cooperative - AwardSpace Database Configuration
define('DB_HOST', 'fdb1030.awardspace.net');
define('DB_USER', '4801748_ikimina');
define('DB_PASS', 'Mucyo123???');
define('DB_NAME', '4801748_ikimina');
define('DB_PORT', 3306);

function getDbConnection() {
    mysqli_report(MYSQLI_REPORT_OFF);
    $conn = new mysqli(DB_HOST, DB_USER, DB_PASS, DB_NAME, DB_PORT);
    if ($conn->connect_error) {
        http_response_code(500);
        echo json_encode([
            'success' => false,
            'message' => 'Database connection failed: ' . $conn->connect_error
        ]);
        exit();
    }
    $conn->set_charset("utf8mb4");
    return $conn;
}
