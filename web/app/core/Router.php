<?php
// Front-controller router: matches the URL to a controller method.
class Router
{
    private $routes = [];

    // $roles: who may open the page. [] = everyone, ['*'] = any logged-in user
    public function get($path, $action, $roles = [])
    {
        $this->add('GET', $path, $action, $roles);
    }

    public function post($path, $action, $roles = [], $checkCsrf = true)
    {
        $this->add('POST', $path, $action, $roles, $checkCsrf);
    }

    private function add($method, $path, $action, $roles, $checkCsrf = true)
    {
        // turn /incidents/{id} into a regex like #^/incidents/(\d+)$#
        $pattern = '#^' . preg_replace('#\{[a-z]+\}#', '(\d+)', $path) . '$#';
        $this->routes[] = compact('method', 'pattern', 'action', 'roles', 'checkCsrf');
    }

    public function dispatch($method, $path)
    {
        foreach ($this->routes as $route) {
            if ($route['method'] !== $method || !preg_match($route['pattern'], $path, $matches)) {
                continue;
            }
            array_shift($matches);

            if ($route['roles']) {
                Auth::requireRole($route['roles']);
            }
            if ($method === 'POST' && $route['checkCsrf']) {
                Csrf::verify();
            }

            [$controllerName, $methodName] = explode('@', $route['action']);
            $controller = new $controllerName();
            $controller->$methodName(...array_map('intval', $matches));
            return;
        }

        http_response_code(404);
        if (str_starts_with($path, '/api/')) {
            header('Content-Type: application/json');
            echo json_encode(['error' => 'Not found']);
            return;
        }
        require APP_DIR . '/views/errors/404.php';
    }
}
