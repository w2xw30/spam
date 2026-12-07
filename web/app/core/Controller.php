<?php
// Parent class for all controllers.
class Controller
{
    // show a view inside the main layout
    protected function view($name, $data = [])
    {
        extract($data);
        $user = Auth::user();
        ob_start();
        require APP_DIR . "/views/$name.php";
        $content = ob_get_clean();
        require APP_DIR . '/views/layout.php';
        unset($_SESSION['old']);
    }

    protected function json($data, $status = 200)
    {
        http_response_code($status);
        header('Content-Type: application/json');
        echo json_encode($data);
        exit;
    }

    // read a JSON request body (used by fetch() and the SMS gateway)
    protected function jsonInput()
    {
        $data = json_decode(file_get_contents('php://input'), true);
        return is_array($data) ? $data : [];
    }

    protected function back($errors = [], $path = null)
    {
        foreach ($errors as $error) {
            flash('error', $error);
        }
        $_SESSION['old'] = $_POST;
        unset($_SESSION['old']['password'], $_SESSION['old']['_csrf']);
        redirect($path ?? request_path());
    }

    protected function requireApiKey()
    {
        $key = $_SERVER['HTTP_X_API_KEY'] ?? '';
        if (!hash_equals(config('api_key'), $key)) {
            $this->json(['error' => 'Invalid API key'], 401);
        }
    }
}
