<?php
// Small functions used everywhere, mostly inside views.

function config($key)
{
    global $config;
    return $config[$key] ?? null;
}

// escape text before printing it in HTML (stops XSS)
function e($value)
{
    return htmlspecialchars((string)$value, ENT_QUOTES, 'UTF-8');
}

// folder the site runs in, e.g. "" or "/sahayog/web/public"
function base_path()
{
    $dir = str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME']));
    return rtrim($dir, '/');
}

function url($path = '/')
{
    return base_path() . $path;
}

function asset($file)
{
    return base_path() . '/assets/' . $file;
}

function request_path()
{
    $path = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);
    $base = base_path();
    if ($base !== '' && str_starts_with($path, $base)) {
        $path = substr($path, strlen($base));
    }
    return '/' . trim($path, '/');
}

function redirect($path)
{
    header('Location: ' . url($path));
    exit;
}

function flash($type, $message)
{
    $_SESSION['flash'][] = ['type' => $type, 'message' => $message];
}

function get_flashes()
{
    $messages = $_SESSION['flash'] ?? [];
    unset($_SESSION['flash']);
    return $messages;
}

// keep form values after a validation error
function old($field, $default = '')
{
    return $_SESSION['old'][$field] ?? $default;
}

function client_ip()
{
    return $_SERVER['REMOTE_ADDR'] ?? '0.0.0.0';
}

function time_ago($datetime)
{
    $seconds = time() - strtotime($datetime);
    if ($seconds < 60) return 'just now';
    if ($seconds < 3600) return floor($seconds / 60) . ' min ago';
    if ($seconds < 86400) return floor($seconds / 3600) . ' h ago';
    return date('j M Y', strtotime($datetime));
}

function label($value)
{
    return ucfirst(str_replace('_', ' ', (string)$value));
}

// reference number shown to reporters, e.g. SHY-000042
function reference($incidentId)
{
    return 'SHY-' . str_pad($incidentId, 6, '0', STR_PAD_LEFT);
}

// small coloured labels used in tables and detail pages
function urgency_badge($urgency)
{
    return '<span class="urgency urgency-' . e($urgency) . '">' . e(label($urgency)) . '</span>';
}

function status_badge($status)
{
    return '<span class="status status-' . e($status) . '">' . e(label($status)) . '</span>';
}

function trust_badge($score)
{
    $level = $score >= 65 ? 'good' : ($score >= 40 ? 'mid' : 'low');
    return '<span class="trust trust-' . $level . '" title="Trust score">' . (int)$score . '</span>';
}

function needs_text($needs)
{
    $list = array_filter(explode(',', (string)$needs));
    return $list ? e(implode(', ', array_map('ucfirst', $list))) : '<span class="muted">-</span>';
}

function selected($a, $b)
{
    return (string)$a === (string)$b ? 'selected' : '';
}
