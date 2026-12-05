<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Something went wrong · Sahayog</title>
    <link rel="stylesheet" href="<?= asset('css/style.css') ?>">
</head>
<body>
<main class="container">
    <p class="muted mono">500</p>
    <h1>Something went wrong</h1>
    <p><?= e($message ?? 'Please try again.') ?></p>
    <p><a href="<?= url('/') ?>">Go to the home page</a></p>
</main>
</body>
</html>
