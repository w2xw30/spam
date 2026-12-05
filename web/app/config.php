<?php
// Change these to match your computer / the college server.
return [
    'db_host' => '127.0.0.1',
    'db_name' => 'sahayog',
    'db_user' => 'root',
    'db_pass' => '',

    'app_name' => 'Sahayog',
    // set to true only when the site runs on https
    'secure_cookies' => false,
    // show full errors while developing, hide them on the real server
    'debug' => true,

    // the SMS gateway and the Java Relief Desk send this key in the X-Api-Key header
    'api_key' => 'dev-sahayog-key-change-me',

    'upload_max_bytes' => 3 * 1024 * 1024,
    'per_page' => 15,
];
