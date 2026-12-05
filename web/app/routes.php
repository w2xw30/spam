<?php
// Every URL of the site. Third argument = roles allowed ([] = everyone, ['*'] = any logged-in user).
$router = new Router();

$responders = ['coordinator', 'operator', 'admin', 'volunteer'];
$staff = ['coordinator', 'operator', 'admin'];
$managers = ['coordinator', 'admin'];

$router->get('/', 'HomeController@index');
$router->get('/track', 'HomeController@track');

$router->get('/login', 'AuthController@showLogin');
$router->post('/login', 'AuthController@login');
$router->get('/register', 'AuthController@showRegister');
$router->post('/register', 'AuthController@register');
$router->post('/logout', 'AuthController@logout', ['*']);
$router->get('/verify', 'AuthController@showVerify', ['*']);
$router->post('/verify', 'AuthController@verify', ['*']);

$router->get('/report', 'ReportController@create');
$router->post('/report', 'ReportController@store');
$router->get('/report/bulk', 'ReportController@bulkForm', $staff);
$router->post('/report/bulk', 'ReportController@bulkStore', $staff);
$router->get('/my-reports', 'ReportController@mine', ['*']);
$router->post('/my-reports/{id}/confirm', 'ReportController@confirmHelp', ['*']);

$router->get('/incidents', 'IncidentController@index', $responders);
$router->get('/incidents/{id}', 'IncidentController@show', $responders);
$router->post('/incidents/{id}/status', 'IncidentController@updateStatus', $managers);
$router->post('/incidents/{id}/category', 'IncidentController@correctCategory', $managers);
$router->post('/incidents/{id}/comment', 'IncidentController@comment', $responders);
$router->post('/incidents/{id}/ground', 'IncidentController@ground', ['volunteer']);
$router->get('/photo/{id}', 'IncidentController@photo', ['*']);

$router->get('/map', 'MapController@index');

$router->get('/volunteer', 'VolunteerController@index', ['volunteer']);
$router->post('/volunteer/profile', 'VolunteerController@saveProfile', ['volunteer']);
$router->post('/volunteer/tasks/{id}', 'VolunteerController@taskStatus', ['volunteer']);

$router->get('/dashboard', 'DashboardController@index', $staff);

$router->get('/admin', 'AdminController@users', ['admin']);
$router->post('/admin/users/{id}', 'AdminController@updateUser', ['admin']);
$router->get('/admin/organisations', 'AdminController@organisations', ['admin']);
$router->post('/admin/organisations', 'AdminController@createOrganisation', ['admin']);
$router->post('/admin/organisations/{id}', 'AdminController@verifyOrganisation', ['admin']);
$router->get('/admin/zones', 'AdminController@zones', ['admin']);
$router->post('/admin/zones', 'AdminController@createZone', ['admin']);
$router->post('/admin/zones/{id}/end', 'AdminController@endZone', ['admin']);
$router->get('/admin/messages', 'AdminController@messages', ['admin']);
$router->post('/admin/messages/{id}', 'AdminController@toggleMessage', ['admin']);
$router->get('/admin/feedback', 'AdminController@feedback', ['admin']);
$router->get('/admin/feedback/export', 'AdminController@feedbackCsv', ['admin']);
$router->get('/admin/audit', 'AdminController@audit', ['admin']);

// JSON API (used by fetch() on our pages, the SMS gateway and the Java Relief Desk)
$router->post('/api/classify', 'ApiController@classify', [], false);
$router->post('/api/sms', 'ApiController@sms', [], false);
$router->post('/api/hotline', 'ApiController@hotline', [], false);
$router->get('/api/map', 'ApiController@map');

return $router;
