<?php
// Front controller: every request comes here, then the router picks the controller.

// php -S (built-in server): let it serve real files like CSS and JS directly
if (PHP_SAPI === 'cli-server' && is_file(__DIR__ . parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH))) {
    return false;
}

require dirname(__DIR__) . '/app/bootstrap.php';
$router = require APP_DIR . '/routes.php';
$router->dispatch($_SERVER['REQUEST_METHOD'], request_path());
