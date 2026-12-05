<?php
// Loaded first on every request: settings, class loading, session and security headers.

define('APP_DIR', __DIR__);
define('STORAGE_DIR', dirname(__DIR__) . '/storage');

$config = require APP_DIR . '/config.php';
date_default_timezone_set('Asia/Kathmandu');

// load a class file from one of these folders when the class is first used
spl_autoload_register(function ($class) {
    foreach (['core', 'models', 'services', 'controllers'] as $folder) {
        $file = APP_DIR . "/$folder/$class.php";
        if (file_exists($file)) {
            require $file;
            return;
        }
    }
});

require APP_DIR . '/core/helpers.php';

// errors: show while developing, log only on the real server
error_reporting(E_ALL);
ini_set('display_errors', $config['debug'] ? '1' : '0');
set_exception_handler(function ($e) use ($config) {
    error_log('[' . date('c') . '] ' . $e->getMessage() . ' in ' . $e->getFile() . ':' . $e->getLine() . "\n",
        3, STORAGE_DIR . '/logs/error.log');
    if (PHP_SAPI === 'cli') {
        echo 'Error: ' . $e->getMessage() . "
";
        return;
    }
    http_response_code(500);
    if (str_starts_with(request_path(), '/api/')) {
        header('Content-Type: application/json');
        echo json_encode(['error' => 'Server error']);
    } else {
        $message = $config['debug'] ? $e->getMessage() : 'Something went wrong. Please try again.';
        require APP_DIR . '/views/errors/500.php';
    }
});

// command line scripts (scripts/*.php) do not need sessions or headers
if (PHP_SAPI === 'cli') {
    return;
}

// secure session cookie
session_set_cookie_params([
    'lifetime' => 0,
    'path' => '/',
    'httponly' => true,              // JavaScript cannot read the cookie
    'secure' => $config['secure_cookies'],
    'samesite' => 'Lax',
]);
session_name('sahayog_session');
session_start();

// security headers
header("Content-Security-Policy: default-src 'self'; script-src 'self' https://unpkg.com; "
    . "style-src 'self' https://unpkg.com; img-src 'self' data: https://*.tile.openstreetmap.org https://unpkg.com; "
    . "frame-ancestors 'none'");
header('X-Content-Type-Options: nosniff');
header('X-Frame-Options: DENY');
header('Referrer-Policy: same-origin');
