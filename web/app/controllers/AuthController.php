<?php
class AuthController extends Controller
{
    public function showLogin()
    {
        if (Auth::check()) redirect('/');
        $this->view('auth/login');
    }

    public function login()
    {
        $email = strtolower(trim($_POST['email'] ?? ''));
        $limitKey = 'login:' . client_ip() . ':' . $email;

        if (RateLimiter::tooMany($limitKey, 5, 15)) {
            $this->back(['Too many attempts. Wait 15 minutes and try again.']);
        }

        $user = User::findByEmail($email);
        if (!$user || !password_verify($_POST['password'] ?? '', $user['password_hash'])) {
            RateLimiter::hit($limitKey);
            $this->back(['Wrong email or password.']);
        }
        if (!$user['is_active']) {
            $this->back(['This account has been disabled. Contact an admin.']);
        }

        RateLimiter::clear($limitKey);
        Auth::login($user);
        Audit::log('login', 'user', $user['id']);

        $next = $_SESSION['after_login'] ?? null;
        unset($_SESSION['after_login']);
        if ($next) {
            header('Location: ' . $next);
            exit;
        }
        redirect($this->homeFor($user['role']));
    }

    private function homeFor($role)
    {
        return match ($role) {
            'volunteer' => '/volunteer',
            'coordinator', 'operator', 'admin' => '/incidents',
            default => '/my-reports',
        };
    }

    public function showRegister()
    {
        if (Auth::check()) redirect('/');
        $this->view('auth/register');
    }

    public function register()
    {
        $v = new Validator($_POST);
        $v->required('name', 'Name')->maxLength('name', 'Name', 100)
          ->required('email', 'Email')->email('email')
          ->phone('phone')
          ->required('password', 'Password')->minLength('password', 'Password', 8)
          ->in('role', 'account type', ['reporter', 'volunteer']);
        $errors = $v->errors();

        $email = strtolower(trim($_POST['email'] ?? ''));
        if (!$errors && User::findByEmail($email)) {
            $errors[] = 'An account with this email already exists.';
        }
        if (($_POST['password'] ?? '') !== ($_POST['password_confirm'] ?? '')) {
            $errors[] = 'Passwords do not match.';
        }
        if ($errors) {
            $this->back($errors);
        }

        $code = (string)random_int(100000, 999999);
        $id = User::create([
            'name' => trim($_POST['name']),
            'email' => $email,
            'phone' => trim($_POST['phone'] ?? '') ?: null,
            'password' => $_POST['password'],
            'role' => $_POST['role'],
            'verify_code' => $code,
        ]);
        $this->sendCode($email, $code);

        Auth::login(User::find($id));
        Audit::log('register', 'user', $id);
        flash('success', 'Account created. We sent a 6-digit code to your email.');
        redirect('/verify');
    }

    // We do not have a mail server, so the email is written to storage/logs/mail.log (simulated).
    private function sendCode($email, $code)
    {
        $line = date('Y-m-d H:i:s') . " To: $email  Your Sahayog code is $code\n";
        file_put_contents(STORAGE_DIR . '/logs/mail.log', $line, FILE_APPEND);
    }

    public function showVerify()
    {
        $this->view('auth/verify');
    }

    public function verify()
    {
        $user = Auth::user();
        if ($user['email_verified']) redirect('/');
        if (RateLimiter::tooMany('verify:' . $user['id'], 5, 15)) {
            $this->back(['Too many attempts. Try again later.']);
        }
        if (!hash_equals((string)$user['verify_code'], trim($_POST['code'] ?? ''))) {
            RateLimiter::hit('verify:' . $user['id']);
            $this->back(['That code is not correct.']);
        }
        Database::query('UPDATE users SET email_verified = 1, verify_code = NULL WHERE id = ?', [$user['id']]);
        flash('success', 'Email verified. Your reports now get a higher trust score.');
        redirect($this->homeFor($user['role']));
    }

    public function logout()
    {
        Audit::log('logout', 'user', Auth::id());
        Auth::logout();
        session_start();
        flash('success', 'You have been logged out.');
        redirect('/');
    }
}
