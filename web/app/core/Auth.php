<?php
// Login state and role checks.
class Auth
{
    private static $user = null;

    public static function login($user)
    {
        session_regenerate_id(true);   // new session id after login (stops session fixation)
        $_SESSION['user_id'] = $user['id'];
        self::$user = $user;
    }

    public static function logout()
    {
        $_SESSION = [];
        session_destroy();
    }

    public static function user()
    {
        if (self::$user === null && isset($_SESSION['user_id'])) {
            self::$user = User::find($_SESSION['user_id']);
            if (!self::$user || !self::$user['is_active']) {
                self::$user = null;
                unset($_SESSION['user_id']);
            }
        }
        return self::$user;
    }

    public static function id()
    {
        return self::user()['id'] ?? null;
    }

    public static function check()
    {
        return self::user() !== null;
    }

    public static function is(...$roles)
    {
        $user = self::user();
        return $user && in_array($user['role'], $roles);
    }

    // people who work on incidents (not plain reporters)
    public static function isResponder()
    {
        return self::is('coordinator', 'operator', 'admin', 'volunteer');
    }

    public static function requireRole($roles)
    {
        if (!self::check()) {
            flash('error', 'Please log in first.');
            $_SESSION['after_login'] = $_SERVER['REQUEST_URI'];
            redirect('/login');
        }
        if ($roles !== ['*'] && !self::is(...$roles)) {
            http_response_code(403);
            require APP_DIR . '/views/errors/403.php';
            exit;
        }
    }
}
